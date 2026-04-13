package com.example.currency_quote_aggregator.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Representa uma cotação individual de um provedor
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Quote {
    
    private QuoteProvider provider;
    private String currency;
    private Double value;
    
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
    
    private Long responseTimeMs;
    private Boolean success;
    private String errorMessage;
    
    /**
     * Cria uma cotação de fallback para quando a API falha
     */
    public static Quote createFallback(QuoteProvider provider, String currency) {
        return Quote.builder()
                .provider(provider)
                .currency(currency)
                .value(0.0)
                .timestamp(LocalDateTime.now())
                .success(false)
                .errorMessage("Serviço indisponível")
                .build();
    }
    
    /**
     * Verifica se a cotação é válida
     */
    public boolean isValid() {
        return success != null && success && value != null && value > 0;
    }
}