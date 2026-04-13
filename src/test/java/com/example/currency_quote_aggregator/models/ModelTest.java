package com.example.currency_quote_aggregator.models;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {
    
    @Test
    @DisplayName("Deve gerar cotação com variação dentro dos limites")
    void testQuoteProviderVariation() {
        double baseValue = 5.00;
        
        for (QuoteProvider provider : QuoteProvider.values()) {
            double quote = provider.generateQuoteValue(baseValue);
            
            double min = baseValue * provider.getMinVariation();
            double max = baseValue * provider.getMaxVariation();
            
            assertTrue(quote >= min && quote <= max,
                    String.format("%s: %f deveria estar entre %f e %f", 
                            provider, quote, min, max));
        }
    }
    
    @Test
    @DisplayName("Deve encontrar melhor cotação corretamente")
    void testFindBestQuote() {
        List<Quote> quotes = Arrays.asList(
                Quote.builder().provider(QuoteProvider.BRASIL_CAMBIO)
                        .value(5.10).success(true).build(),
                Quote.builder().provider(QuoteProvider.EXCHANGE_NOW)
                        .value(5.25).success(true).build(),
                Quote.builder().provider(QuoteProvider.CURRENCY_HUB)
                        .value(5.15).success(true).build()
        );
        
        QuoteResponse response = QuoteResponse.success("USD", quotes, 100L, "TEST");
        
        assertEquals(5.25, response.getBestQuote());
        assertEquals("Exchange Now", response.getProvider());
        assertEquals(3, response.getSuccessfulProviders());
    }
    
    @Test
    @DisplayName("Deve ignorar cotações inválidas")
    void testIgnoreInvalidQuotes() {
        List<Quote> quotes = Arrays.asList(
                Quote.builder().provider(QuoteProvider.BRASIL_CAMBIO)
                        .value(5.10).success(true).build(),
                Quote.builder().provider(QuoteProvider.EXCHANGE_NOW)
                        .value(0.0).success(false).build(),  // Inválida
                Quote.builder().provider(QuoteProvider.CURRENCY_HUB)
                        .value(5.15).success(true).build()
        );
        
        QuoteResponse response = QuoteResponse.success("USD", quotes, 100L, "TEST");
        
        assertEquals(5.15, response.getBestQuote());
        assertEquals(2, response.getSuccessfulProviders());
        assertEquals(1, response.getFailedQuotes().size());
    }
    
    @Test
    @DisplayName("Deve validar moedas suportadas")
    void testCurrencyValidation() {
        assertTrue(Currency.isSupported("USD"));
        assertTrue(Currency.isSupported("eur"));
        assertFalse(Currency.isSupported("XYZ"));
        
        assertDoesNotThrow(() -> Currency.fromCode("USD"));
        assertThrows(IllegalArgumentException.class, 
                () -> Currency.fromCode("INVALID"));
    }
    
    @Test
    @DisplayName("Deve calcular métricas de comparação corretamente")
    void testComparisonMetrics() {
        long blockingTime = 9000L;
        long reactiveTime = 3000L;
        
        ComparisonResult.ComparisonMetrics metrics = 
                ComparisonResult.ComparisonMetrics.calculate(blockingTime, reactiveTime);
        
        assertEquals(6000L, metrics.getTimeDifferenceMs());
        assertEquals(3.0, metrics.getSpeedupFactor());
        assertTrue(metrics.getPerformanceImprovement().contains("66"));
    }
}