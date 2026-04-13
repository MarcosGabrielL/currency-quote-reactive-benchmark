package com.example.currency_quote_aggregator.client;
 
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.currency_quote_aggregator.models.QuoteProvider;

import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class FxRatesApiClientTest {
    
    @Autowired
    private FxRatesApiClient client;
    
    @Test
    void testFetchQuoteBlocking() {
        var quote = client.fetchQuoteBlocking(QuoteProvider.BRASIL_CAMBIO, "USD");
        
        assertNotNull(quote);
        assertTrue(quote.getSuccess());
        assertTrue(quote.getValue() > 0);
        assertNotNull(quote.getResponseTimeMs());
        
        System.out.println("✅ Bloqueante: " + quote.getValue() + 
                          " em " + quote.getResponseTimeMs() + "ms");
    }
    
    @Test
    void testFetchQuoteReactive() {
        var mono = client.fetchQuoteReactive(QuoteProvider.EXCHANGE_NOW, "EUR");
        
        StepVerifier.create(mono)
                .assertNext(quote -> {
                    assertNotNull(quote);
                    assertTrue(quote.getSuccess());
                    assertTrue(quote.getValue() > 0);
                    System.out.println("✅ Reativo: " + quote.getValue() + 
                                      " em " + quote.getResponseTimeMs() + "ms");
                })
                .verifyComplete();
    }
}