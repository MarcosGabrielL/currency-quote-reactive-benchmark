package com.example.currency_quote_aggregator.controller;


import com.example.currency_quote_aggregator.config.FxRatesConfig;
import com.example.currency_quote_aggregator.models.ComparisonResult;
import com.example.currency_quote_aggregator.models.Currency;
import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.models.QuoteProvider;
import com.example.currency_quote_aggregator.models.QuoteResponse;
import com.example.currency_quote_aggregator.service.RestTemplateQuoteService;
import com.example.currency_quote_aggregator.service.WebClientQuoteService;
 
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/quotes")
@RequiredArgsConstructor
public class QuoteController {
    
    private final RestTemplateQuoteService restTemplateService;
    private final WebClientQuoteService webClientService;
    
    // ========== ENDPOINTS BLOQUEANTES ==========
    
    @GetMapping("/blocking/sequential/{currency}")
    public ResponseEntity<QuoteResponse> getQuoteBlockingSequential(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [BLOQUEANTE-SEQUENCIAL] {}", currency);
        return ResponseEntity.ok(restTemplateService.getBestQuoteSequential(currency));
    }
    
    @GetMapping("/blocking/parallel/{currency}")
    public ResponseEntity<QuoteResponse> getQuoteBlockingParallel(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [BLOQUEANTE-PARALELO] {}", currency);
        return ResponseEntity.ok(restTemplateService.getBestQuoteParallel(currency));
    }
    
    // ========== ENDPOINTS REATIVOS ==========
    
    @GetMapping("/reactive/{currency}")
    public Mono<ResponseEntity<QuoteResponse>> getQuoteReactive(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [REATIVO-ZIP] {}", currency);
        
        return webClientService.getBestQuoteReactive(currency)
                .map(ResponseEntity::ok);
    }
    
    @GetMapping("/reactive/flux/{currency}")
    public Mono<ResponseEntity<QuoteResponse>> getQuoteReactiveFlux(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [REATIVO-FLUX] {}", currency);
        
        return webClientService.getBestQuoteReactiveFlux(currency)
                .map(ResponseEntity::ok);
    }
    
    @GetMapping("/reactive/first/{currency}")
    public Mono<ResponseEntity<QuoteResponse>> getFirstQuoteReactive(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [REATIVO-FIRST] {}", currency);
        
        return webClientService.getFirstQuoteReactive(currency)
                .map(ResponseEntity::ok);
    }
    
    @GetMapping("/reactive/threshold/{currency}")
    public Mono<ResponseEntity<QuoteResponse>> getQuoteAboveThreshold(
            @PathVariable String currency,
            @RequestParam(defaultValue = "0.15") double threshold) {
        validateCurrency(currency);
        log.info("📞 [REATIVO-THRESHOLD] {} (threshold={})", currency, threshold);
        
        return webClientService.getBestQuoteAboveThreshold(currency, threshold)
                .map(ResponseEntity::ok);
    }
    
    // ========== STREAMING (Server-Sent Events) ==========
    
    @GetMapping(value = "/reactive/stream/{currency}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Quote> streamQuotesReactive(@PathVariable String currency) {
        validateCurrency(currency);
        log.info("📞 [REATIVO-STREAM] {}", currency);
        
        return webClientService.streamQuotesReactive(currency)
                .delayElements(Duration.ofMillis(100));  // Pequeno delay para visualização
    }
    
    // ========== COMPARAÇÃO ==========
    
    @GetMapping("/compare/{currency}")
    public Mono<ResponseEntity<ComparisonResult>> compareMethods(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📊 [COMPARAÇÃO] {}", currency);
        
        // Executa bloqueante sequencial (síncrono)
        QuoteResponse blockingResponse = restTemplateService.getBestQuoteSequential(currency);
        
        // Executa reativo e combina resultados
        return webClientService.getBestQuoteReactive(currency)
                .map(reactiveResponse -> {
                    ComparisonResult result = ComparisonResult.create(
                            currency, blockingResponse, reactiveResponse);
                    
                    logComparison(result);
                    return ResponseEntity.ok(result);
                });
    }
    
    @GetMapping("/compare/full/{currency}")
    public Mono<ResponseEntity<Map<String, Object>>> compareAllMethods(
            @PathVariable String currency) {
        validateCurrency(currency);
        log.info("📊 [COMPARAÇÃO-COMPLETA] {}", currency);
        
        // Executa todos os métodos
        QuoteResponse blockingSeq = restTemplateService.getBestQuoteSequential(currency);
        QuoteResponse blockingPar = restTemplateService.getBestQuoteParallel(currency);
        
        return Mono.zip(
                webClientService.getBestQuoteReactive(currency),
                webClientService.getFirstQuoteReactive(currency)
        ).map(tuple -> {
            QuoteResponse reactiveZip = tuple.getT1();
            QuoteResponse reactiveFirst = tuple.getT2();
            
            Map<String, Object> comparison = Map.of(
                    "currency", currency,
                    "methods", Map.of(
                            "blocking_sequential", methodInfo(blockingSeq),
                            "blocking_parallel", methodInfo(blockingPar),
                            "reactive_zip", methodInfo(reactiveZip),
                            "reactive_first", methodInfo(reactiveFirst)
                    ),
                    "winner", findFastestMethod(blockingSeq, blockingPar, reactiveZip, reactiveFirst)
            );
            
            return ResponseEntity.ok(comparison);
        });
    }
    
    // ========== UTILITÁRIOS ==========
    
    private void validateCurrency(String currency) {
        if (!Currency.isSupported(currency)) {
            throw new IllegalArgumentException(
                    "Moeda não suportada: " + currency +
                    ". Suportadas: " + String.join(", ", Currency.getSupportedCurrencies())
            );
        }
    }
    
    private void logComparison(ComparisonResult result) {
        log.info("""
                📊 RESULTADO DA COMPARAÇÃO:
                   Bloqueante Sequencial: {}ms - {}
                   Reativo Zip:           {}ms - {}
                   Melhoria:              {}
                   Recomendação:          {}
                """,
                result.getBlocking().getResponseTimeMs(),
                result.getBlocking().getBestQuote(),
                result.getReactive().getResponseTimeMs(),
                result.getReactive().getBestQuote(),
                result.getComparison().getPerformanceImprovement(),
                result.getComparison().getRecommendation());
    }
    
    private Map<String, Object> methodInfo(QuoteResponse response) {
        return Map.of(
                "time_ms", response.getResponseTimeMs(),
                "best_quote", response.getBestQuote(),
                "provider", response.getProvider() != null ? response.getProvider() : "N/A",
                "successful", response.getSuccessfulProviders(),
                "method", response.getMethod()
        );
    }
    
    private String findFastestMethod(QuoteResponse... responses) {
        QuoteResponse fastest = null;
        long minTime = Long.MAX_VALUE;
        
        for (QuoteResponse r : responses) {
            if (r != null && r.getResponseTimeMs() < minTime) {
                minTime = r.getResponseTimeMs();
                fastest = r;
            }
        }
        
        return fastest != null ? fastest.getMethod() : "N/A";
    }
}