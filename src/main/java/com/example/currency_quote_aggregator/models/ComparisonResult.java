package com.example.currency_quote_aggregator.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO para comparar resultados bloqueante vs reativo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComparisonResult {
    
    private String currency;
    private LocalDateTime timestamp;
    
    private MethodComparison blocking;
    private MethodComparison reactive;
    
    private ComparisonMetrics comparison;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MethodComparison {
        private Long responseTimeMs;
        private Double bestQuote;
        private String provider;
        private Integer successfulProviders;
        private Integer totalProviders;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ComparisonMetrics {
        private Long timeDifferenceMs;
        private Double speedupFactor;
        private String performanceImprovement;
        private String recommendation;
        
        public static ComparisonMetrics calculate(long blockingTime, long reactiveTime) {
            long diff = blockingTime - reactiveTime;
            double speedup = (double) blockingTime / reactiveTime;
            
            String improvement = String.format("%.1f%% mais rápido", 
                    ((double) diff / blockingTime) * 100);
            
            String recommendation;
            if (speedup > 2.0) {
                recommendation = "⚡ Use WebClient para melhor performance";
            } else if (speedup > 1.5) {
                recommendation = "📊 WebClient tem vantagem significativa";
            } else {
                recommendation = "🤔 Considere complexidade vs benefício";
            }
            
            return ComparisonMetrics.builder()
                    .timeDifferenceMs(diff)
                    .speedupFactor(speedup)
                    .performanceImprovement(improvement)
                    .recommendation(recommendation)
                    .build();
        }
    }
    
    /**
     * Cria resultado da comparação
     */
    public static ComparisonResult create(String currency, 
                                         QuoteResponse blockingResponse,
                                         QuoteResponse reactiveResponse) {
        return ComparisonResult.builder()
                .currency(currency)
                .timestamp(LocalDateTime.now())
                .blocking(MethodComparison.builder()
                        .responseTimeMs(blockingResponse.getResponseTimeMs())
                        .bestQuote(blockingResponse.getBestQuote())
                        .provider(blockingResponse.getProvider())
                        .successfulProviders(blockingResponse.getSuccessfulProviders())
                        .totalProviders(blockingResponse.getTotalProviders())
                        .build())
                .reactive(MethodComparison.builder()
                        .responseTimeMs(reactiveResponse.getResponseTimeMs())
                        .bestQuote(reactiveResponse.getBestQuote())
                        .provider(reactiveResponse.getProvider())
                        .successfulProviders(reactiveResponse.getSuccessfulProviders())
                        .totalProviders(reactiveResponse.getTotalProviders())
                        .build())
                .comparison(ComparisonMetrics.calculate(
                        blockingResponse.getResponseTimeMs(),
                        reactiveResponse.getResponseTimeMs()))
                .build();
    }
}