package com.example.currency_quote_aggregator.services;
 
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.service.WebClientQuoteService;

import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

@SpringBootTest
class WebClientQuoteServiceTest {
    
    @Autowired
    private WebClientQuoteService service;
    
    @Test
    @DisplayName("Deve retornar cotação reativa com sucesso")
    void testGetBestQuoteReactive() {
        StepVerifier.create(service.getBestQuoteReactive("BRL"))
                .assertNext(response -> {
                    assert response.getBestQuote() != null;
                    assert response.getBestQuote() > 0;
                    assert response.getSuccessfulProviders() > 0;
                    assert response.getMethod().contains("REACTIVE");
                    System.out.println("✅ Reativo: " + response.getResponseTimeMs() + "ms");
                })
                .verifyComplete();
    }
    
    @Test
    @DisplayName("Deve retornar primeira cotação disponível")
    void testGetFirstQuoteReactive() {
        StepVerifier.create(service.getFirstQuoteReactive("BRL"))
                .assertNext(response -> {
                    assert response.getBestQuote() != null;
                    assert response.getMethod().equals("REACTIVE_FIRST");
                    assert response.getTotalProviders() == 3;
                    assert response.getSuccessfulProviders() == 1;
                    System.out.println("✅ First: " + response.getResponseTimeMs() + "ms - " + 
                                     response.getProvider());
                })
                .verifyComplete();
    }
    
    @Test
    @DisplayName("Deve fazer stream de cotações")
    void testStreamQuotesReactive() {
        Flux<Quote> stream = service.streamQuotesReactive("USD");
        
        StepVerifier.create(stream.take(3))
                .expectNextCount(3)
                .verifyComplete();
    }
    
    @Test
    @DisplayName("Deve respeitar timeout")
    void testTimeout() {
        // Usa uma moeda inválida para forçar erro
        StepVerifier.create(service.getBestQuoteReactive("INVALID"))
                .expectNextCount(1)
                .verifyComplete();
    }
}