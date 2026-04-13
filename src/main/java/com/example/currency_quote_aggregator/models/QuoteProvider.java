package com.example.currency_quote_aggregator.models;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Enum que representa os provedores de cotação simulados
 */
@Getter
@RequiredArgsConstructor
public enum QuoteProvider {
    
    BRASIL_CAMBIO("Brasil Câmbio", "/api1", 0.95, 1.05),     // Variação de -5% a +5%
    EXCHANGE_NOW("Exchange Now", "/api2", 0.92, 1.08),        // Variação de -8% a +8%
    CURRENCY_HUB("Currency Hub", "/api3", 0.97, 1.03);        // Variação de -3% a +3%
    
    private final String displayName;
    private final String endpoint;
    private final double minVariation;  // Multiplicador mínimo
    private final double maxVariation;  // Multiplicador máximo
    
    /**
     * Gera uma cotação base variando entre os limites definidos
     */
    public double generateQuoteValue(double baseValue) {
        double variation = minVariation + (Math.random() * (maxVariation - minVariation));
        return baseValue * variation;
    }
    
    @Override
    public String toString() {
        return displayName;
    }
}