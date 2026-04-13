package com.example.currency_quote_aggregator.models;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO de resposta para o cliente com a melhor cotação
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuoteResponse {
    
    private String currency;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private LocalDateTime timestamp;
    
    private Double bestQuote;
    private String provider;
    
    private List<Quote> allQuotes;
    private List<Quote> failedQuotes;
    
    private Long responseTimeMs;
    private String method;  // "BLOCKING" ou "REACTIVE"
    
    private Integer totalProviders;
    private Integer successfulProviders;
    
    /**
     * Método factory para criar resposta de sucesso
     */
    public static QuoteResponse success(String currency, List<Quote> quotes, 
                                       long responseTimeMs, String method) {
        List<Quote> successfulQuotes = quotes.stream()
                .filter(Quote::isValid)
                .toList();
        
        List<Quote> failedQuotes = quotes.stream()
                .filter(q -> !q.isValid())
                .toList();
        
        Quote bestQuote = successfulQuotes.stream()
                .max((q1, q2) -> Double.compare(q1.getValue(), q2.getValue()))
                .orElse(null);
        
        return QuoteResponse.builder()
                .currency(currency)
                .timestamp(LocalDateTime.now())
                .bestQuote(bestQuote != null ? bestQuote.getValue() : null)
                .provider(bestQuote != null ? bestQuote.getProvider().getDisplayName() : null)
                .allQuotes(successfulQuotes)
                .failedQuotes(failedQuotes)
                .responseTimeMs(responseTimeMs)
                .method(method)
                .totalProviders(quotes.size())
                .successfulProviders(successfulQuotes.size())
                .build();
    }
    
    /**
     * Método factory para resposta de erro total
     */
    public static QuoteResponse error(String currency, String errorMessage, 
                                     long responseTimeMs, String method) {
        return QuoteResponse.builder()
                .currency(currency)
                .timestamp(LocalDateTime.now())
                .bestQuote(null)
                .provider(null)
                .allQuotes(List.of())
                .failedQuotes(List.of())
                .responseTimeMs(responseTimeMs)
                .method(method)
                .totalProviders(0)
                .successfulProviders(0)
                .build();
    }
}