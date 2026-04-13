package com.example.currency_quote_aggregator.service;
 
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.example.currency_quote_aggregator.client.FxRatesApiClient;
import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.models.QuoteProvider;
import com.example.currency_quote_aggregator.models.QuoteResponse;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

/**
 * Serviço de cotação usando WebClient e Project Reactor (REATIVO)
 * 
 * Programação reativa:
 * - Mono.zip para paralelismo
 * - Flux para streams de dados
 * - Operadores: flatMap, map, filter, timeout, retry, onErrorResume
 * - Schedulers para controle de threads
 * - Backpressure e buffering
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebClientQuoteService {
    
    private final FxRatesApiClient apiClient;
    
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
    private static final int MAX_RETRIES = 2;
    private static final Duration RETRY_BACKOFF = Duration.ofMillis(500);
    
    /**
     * Método PRINCIPAL - Busca cotações em paralelo usando Mono.zip
     * 
     * Vantagens:
     * - Não bloqueante (threads não ficam esperando)
     * - Execução paralela real
     * - Composição declarativa
     * - Tratamento de erros elegante
     */
    public Mono<QuoteResponse> getBestQuoteReactive(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔵 [REATIVO-ZIP] Iniciando 3 chamadas PARALELAS para {}", targetCurrency);
        
        // Cria Monos independentes para cada chamada
        Mono<Quote> quote1 = fetchQuoteWithRetry(QuoteProvider.BRASIL_CAMBIO, targetCurrency)
                .doOnSubscribe(s -> log.info("🔵 [1/3] Iniciando USD → {}", targetCurrency))
                .doOnSuccess(q -> logQuoteSuccess(1, q))
                .doOnError(e -> logQuoteError(1, e));
        
        Mono<Quote> quote2 = fetchQuoteWithRetry(QuoteProvider.EXCHANGE_NOW, targetCurrency)
                .doOnSubscribe(s -> log.info("🔵 [2/3] Iniciando EUR → {}", targetCurrency))
                .doOnSuccess(q -> logQuoteSuccess(2, q))
                .doOnError(e -> logQuoteError(2, e));
        
        Mono<Quote> quote3 = fetchQuoteWithRetry(QuoteProvider.CURRENCY_HUB, targetCurrency)
                .doOnSubscribe(s -> log.info("🔵 [3/3] Iniciando GBP → {}", targetCurrency))
                .doOnSuccess(q -> logQuoteSuccess(3, q))
                .doOnError(e -> logQuoteError(3, e));
        
        // Mono.zip combina resultados de todas as chamadas
        return Mono.zip(quote1, quote2, quote3)
                .timeout(DEFAULT_TIMEOUT)
                .map(tuple -> buildQuoteResponse(
                        targetCurrency,
                        List.of(tuple.getT1(), tuple.getT2(), tuple.getT3()),
                        startTime,
                        "REACTIVE_ZIP"
                ))
                .doOnSuccess(response -> log.info("🔵 [REACTIVE-ZIP] Sucesso: {}ms", 
                        response.getResponseTimeMs()))
                .onErrorResume(TimeoutException.class, e -> 
                        handleTimeout(targetCurrency, startTime, e))
                .onErrorResume(e -> 
                        handleGenericError(targetCurrency, startTime, e));
    }
    
    /**
     * Método usando Flux para demonstrar operações em stream
     * Ideal para quando temos N provedores dinâmicos
     */
    public Mono<QuoteResponse> getBestQuoteReactiveFlux(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔵 [REATIVO-FLUX] Iniciando stream de cotações para {}", targetCurrency);
        
        // Flux.fromArray cria um stream a partir dos provedores
        return Flux.fromArray(QuoteProvider.values())
                .parallel()  // Habilita execução paralela
                .runOn(Schedulers.parallel())  // Usa thread pool paralelo
                .flatMap(provider -> fetchQuoteWithRetry(provider, targetCurrency))
                .sequential()  // Volta para sequencial para ordenação
                .collectList()
                .map(quotes -> buildQuoteResponse(
                        targetCurrency,
                        quotes,
                        startTime,
                        "REACTIVE_FLUX"
                ))
                .doOnSuccess(response -> log.info("🔵 [REACTIVE-FLUX] Sucesso: {}ms", 
                        response.getResponseTimeMs()));
    }
    
    /**
     * Busca cotação individual com retry e timeout
     */
    private Mono<Quote> fetchQuoteWithRetry(QuoteProvider provider, String currency) {
        return apiClient.fetchQuoteReactive(provider, currency)
                .timeout(Duration.ofSeconds(5))  // Timeout por chamada
                .retryWhen(
                        reactor.util.retry.Retry.backoff(MAX_RETRIES, RETRY_BACKOFF)
                                .doBeforeRetry(retrySignal -> 
                                        log.warn("🔄 Retentativa {} para {} após erro: {}",
                                                retrySignal.totalRetries() + 1,
                                                provider.getDisplayName(),
                                                retrySignal.failure().getMessage()))
                )
                .onErrorResume(e -> {
                    log.error("❌ Falha definitiva para {} após {} tentativas", 
                            provider.getDisplayName(), MAX_RETRIES + 1);
                    return Mono.just(Quote.createFallback(provider, currency));
                });
    }
    
    /**
     * Versão com FIRST COME - Retorna a primeira cotação que chegar
     * Demonstra o operador Mono.firstWithSignal
     */
    public Mono<QuoteResponse> getFirstQuoteReactive(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔵 [REATIVO-FIRST] Buscando primeira cotação disponível para {}", targetCurrency);
        
        // Cria Monos para cada provedor
        Mono<Quote> quote1 = apiClient.fetchQuoteReactive(QuoteProvider.BRASIL_CAMBIO, targetCurrency);
        Mono<Quote> quote2 = apiClient.fetchQuoteReactive(QuoteProvider.EXCHANGE_NOW, targetCurrency);
        Mono<Quote> quote3 = apiClient.fetchQuoteReactive(QuoteProvider.CURRENCY_HUB, targetCurrency);
        
        // firstWithSignal retorna o primeiro Mono que emitir um sinal (sucesso ou erro)
        return Mono.firstWithSignal(quote1, quote2, quote3)
                .timeout(DEFAULT_TIMEOUT)
                .map(quote -> {
                    long totalTime = System.currentTimeMillis() - startTime;
                    log.info("🔵 [REATIVO-FIRST] Primeiro a responder: {} em {}ms",
                            quote.getProvider().getDisplayName(), totalTime);
                    
                    return QuoteResponse.builder()
                            .currency(targetCurrency)
                            .timestamp(LocalDateTime.now())
                            .bestQuote(quote.getValue())
                            .provider(quote.getProvider().getDisplayName())
                            .allQuotes(List.of(quote))
                            .responseTimeMs(totalTime)
                            .method("REACTIVE_FIRST")
                            .totalProviders(3)
                            .successfulProviders(quote.isValid() ? 1 : 0)
                            .build();
                });
    }
    
    /**
     * Versão com FILTRO - Busca apenas cotações acima de um limite
     */
    public Mono<QuoteResponse> getBestQuoteAboveThreshold(String targetCurrency, double threshold) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔵 [REATIVO-THRESHOLD] Buscando cotações > {} para {}", threshold, targetCurrency);
        
        return Flux.fromArray(QuoteProvider.values())
                .flatMap(provider -> apiClient.fetchQuoteReactive(provider, targetCurrency))
                .filter(quote -> quote.isValid() && quote.getValue() > threshold)
                .collectList()
                .flatMap(quotes -> {
                    if (quotes.isEmpty()) {
                        return Mono.error(new RuntimeException(
                                "Nenhuma cotação acima de " + threshold));
                    }
                    return Mono.just(quotes);
                })
                .map(quotes -> buildQuoteResponse(
                        targetCurrency,
                        quotes,
                        startTime,
                        "REACTIVE_THRESHOLD"
                ));
    }
    
    /**
     * Versão com MERGE - Combina resultados à medida que chegam
     */
    public Flux<Quote> streamQuotesReactive(String targetCurrency) {
        log.info("🔵 [REATIVO-STREAM] Iniciando stream de cotações para {}", targetCurrency);
        
        return Flux.merge(
                apiClient.fetchQuoteReactive(QuoteProvider.BRASIL_CAMBIO, targetCurrency),
                apiClient.fetchQuoteReactive(QuoteProvider.EXCHANGE_NOW, targetCurrency),
                apiClient.fetchQuoteReactive(QuoteProvider.CURRENCY_HUB, targetCurrency)
        ).doOnNext(quote -> log.info("📡 Quote recebida: {} - {}",
                quote.getProvider().getDisplayName(), quote.getValue()));
    }
    
    /**
     * Versão com ZIP para comparação com RestTemplate paralelo
     */
    public Mono<QuoteResponse> getBestQuoteReactiveZipWhen(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔵 [REATIVO-ZIPWHEN] Iniciando para {}", targetCurrency);
        
        return apiClient.fetchQuoteReactive(QuoteProvider.BRASIL_CAMBIO, targetCurrency)
                .zipWith(apiClient.fetchQuoteReactive(QuoteProvider.EXCHANGE_NOW, targetCurrency))
                .zipWith(apiClient.fetchQuoteReactive(QuoteProvider.CURRENCY_HUB, targetCurrency))
                .map(tuple -> {
                    Quote quote1 = tuple.getT1().getT1();
                    Quote quote2 = tuple.getT1().getT2();
                    Quote quote3 = tuple.getT2();
                    
                    return buildQuoteResponse(
                            targetCurrency,
                            List.of(quote1, quote2, quote3),
                            startTime,
                            "REACTIVE_ZIPWHEN"
                    );
                });
    }
    
    /**
     * Método utilitário para construir QuoteResponse
     */
    private QuoteResponse buildQuoteResponse(String currency, List<Quote> quotes, 
                                             long startTime, String method) {
        long totalTime = System.currentTimeMillis() - startTime;
        
        // Encontra a melhor cotação válida
        Quote bestQuote = quotes.stream()
                .filter(Quote::isValid)
                .max(Comparator.comparing(Quote::getValue))
                .orElse(null);
        
        log.info("🔵 [{}] TOTAL: {}ms - Melhor: {} ({})",
                method, totalTime,
                bestQuote != null ? bestQuote.getValue() : "N/A",
                bestQuote != null ? bestQuote.getProvider().getDisplayName() : "N/A");
        
        return QuoteResponse.builder()
                .currency(currency)
                .timestamp(LocalDateTime.now())
                .bestQuote(bestQuote != null ? bestQuote.getValue() : null)
                .provider(bestQuote != null ? bestQuote.getProvider().getDisplayName() : null)
                .allQuotes(quotes.stream().filter(Quote::isValid).toList())
                .failedQuotes(quotes.stream().filter(q -> !q.isValid()).toList())
                .responseTimeMs(totalTime)
                .method(method)
                .totalProviders(quotes.size())
                .successfulProviders((int) quotes.stream().filter(Quote::isValid).count())
                .build();
    }
    
    /**
     * Handlers de erro
     */
    private Mono<QuoteResponse> handleTimeout(String currency, long startTime, TimeoutException e) {
        long totalTime = System.currentTimeMillis() - startTime;
        log.error("⏰ Timeout após {}ms para {}", totalTime, currency);
        
        return Mono.just(QuoteResponse.error(
                currency,
                "Timeout: operação excedeu " + DEFAULT_TIMEOUT.getSeconds() + "s",
                totalTime,
                "REACTIVE_TIMEOUT"
        ));
    }
    
    private Mono<QuoteResponse> handleGenericError(String currency, long startTime, Throwable e) {
        long totalTime = System.currentTimeMillis() - startTime;
        log.error("❌ Erro na consulta reativa: {}", e.getMessage());
        
        return Mono.just(QuoteResponse.error(
                currency,
                "Erro: " + e.getMessage(),
                totalTime,
                "REACTIVE_ERROR"
        ));
    }
    
    /**
     * Métodos de log
     */
    private void logQuoteSuccess(int index, Quote quote) {
        if (quote.isValid()) {
            log.info("✅ [{}] Sucesso: {} → {} em {}ms",
                    index,
                    quote.getProvider().getDisplayName(),
                    quote.getValue(),
                    quote.getResponseTimeMs());
        } else {
            log.warn("⚠️ [{}] Fallback usado para {}", 
                    index, quote.getProvider().getDisplayName());
        }
    }
    
    private void logQuoteError(int index, Throwable e) {
        log.error("❌ [{}] Erro: {}", index, e.getMessage());
    }
}