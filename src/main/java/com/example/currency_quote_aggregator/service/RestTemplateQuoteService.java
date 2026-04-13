package com.example.currency_quote_aggregator.service;
 
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.example.currency_quote_aggregator.client.FxRatesApiClient;
import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.models.QuoteProvider;
import com.example.currency_quote_aggregator.models.QuoteResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Serviço de cotação usando RestTemplate (BLOQUEANTE)
 * 
 * Demonstra chamadas SEQUENCIAIS à mesma API com diferentes parâmetros
 * Cada chamada bloqueia a thread até receber resposta
 * Tempo total = soma dos tempos de cada chamada
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RestTemplateQuoteService {
    
    private final FxRatesApiClient apiClient;
    
    /**
     * Busca cotações de forma SEQUENCIAL (bloqueante)
     * 
     * Faz 3 chamadas à FxRatesAPI, uma após a outra:
     * 1. USD como base (cotação em BRL)
     * 2. EUR como base (cotação em BRL)
     * 3. GBP como base (cotação em BRL)
     * 
     * Cada chamada leva ~500-1000ms
     * Tempo total = 1500-3000ms
     */
    public QuoteResponse getBestQuoteSequential(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🔴 [BLOQUEANTE] Iniciando 3 chamadas SEQUENCIAIS para {}", targetCurrency);
        
        List<Quote> quotes = new ArrayList<>();
        
        // Chamada 1: USD → targetCurrency (BLOQUEANTE - thread espera)
        log.info("🔴 [BLOQUEANTE] Chamada 1/3: USD → {} ...", targetCurrency);
        Quote quote1 = apiClient.fetchQuoteBlocking(
                QuoteProvider.BRASIL_CAMBIO,  // Usa USD como base
                targetCurrency
        );
        quotes.add(quote1);
        log.info("🔴 [BLOQUEANTE] Chamada 1 concluída: {} em {}ms", 
                 quote1.getValue(), quote1.getResponseTimeMs());
        
        // Chamada 2: EUR → targetCurrency (BLOQUEANTE - thread espera)
        log.info("🔴 [BLOQUEANTE] Chamada 2/3: EUR → {} ...", targetCurrency);
        Quote quote2 = apiClient.fetchQuoteBlocking(
                QuoteProvider.EXCHANGE_NOW,  // Usa EUR como base
                targetCurrency
        );
        quotes.add(quote2);
        log.info("🔴 [BLOQUEANTE] Chamada 2 concluída: {} em {}ms", 
                 quote2.getValue(), quote2.getResponseTimeMs());
        
        // Chamada 3: GBP → targetCurrency (BLOQUEANTE - thread espera)
        log.info("🔴 [BLOQUEANTE] Chamada 3/3: GBP → {} ...", targetCurrency);
        Quote quote3 = apiClient.fetchQuoteBlocking(
                QuoteProvider.CURRENCY_HUB,  // Usa GBP como base
                targetCurrency
        );
        quotes.add(quote3);
        log.info("🔴 [BLOQUEANTE] Chamada 3 concluída: {} em {}ms", 
                 quote3.getValue(), quote3.getResponseTimeMs());
        
        long totalTime = System.currentTimeMillis() - startTime;
        log.info("🔴 [BLOQUEANTE] TOTAL: {}ms (sequencial)", totalTime);
        
        return QuoteResponse.success(
                targetCurrency, 
                quotes, 
                totalTime, 
                "BLOCKING_SEQUENTIAL"
        );
    }
    
    /**
     * Versão PARALELA usando Threads (ainda bloqueante, mas concorrente)
     * Para comparação mais justa com WebClient
     */
    public QuoteResponse getBestQuoteParallel(String targetCurrency) {
        long startTime = System.currentTimeMillis();
        
        log.info("🟠 [BLOQUEANTE-PARALELO] Iniciando 3 chamadas PARALELAS para {}", targetCurrency);
        
        List<Quote> quotes = new ArrayList<>();
        
        // Cria threads para cada chamada
        Thread thread1 = new Thread(() -> {
            Quote q = apiClient.fetchQuoteBlocking(QuoteProvider.BRASIL_CAMBIO, targetCurrency);
            synchronized (quotes) {
                quotes.add(q);
            }
            log.info("🟠 Thread 1 concluída: {} em {}ms", q.getValue(), q.getResponseTimeMs());
        });
        
        Thread thread2 = new Thread(() -> {
            Quote q = apiClient.fetchQuoteBlocking(QuoteProvider.EXCHANGE_NOW, targetCurrency);
            synchronized (quotes) {
                quotes.add(q);
            }
            log.info("🟠 Thread 2 concluída: {} em {}ms", q.getValue(), q.getResponseTimeMs());
        });
        
        Thread thread3 = new Thread(() -> {
            Quote q = apiClient.fetchQuoteBlocking(QuoteProvider.CURRENCY_HUB, targetCurrency);
            synchronized (quotes) {
                quotes.add(q);
            }
            log.info("🟠 Thread 3 concluída: {} em {}ms", q.getValue(), q.getResponseTimeMs());
        });
        
        // Inicia todas as threads
        thread1.start();
        thread2.start();
        thread3.start();
        
        // Espera todas terminarem (BLOQUEANTE)
        try {
            thread1.join();
            thread2.join();
            thread3.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread interrompida", e);
        }
        
        long totalTime = System.currentTimeMillis() - startTime;
        log.info("🟠 [BLOQUEANTE-PARALELO] TOTAL: {}ms (paralelo com threads)", totalTime);
        
        return QuoteResponse.success(
                targetCurrency, 
                quotes, 
                totalTime, 
                "BLOCKING_PARALLEL"
        );
    }
}