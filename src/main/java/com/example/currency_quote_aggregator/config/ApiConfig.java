package com.example.currency_quote_aggregator.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Configurações para chamadas às APIs
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiConfig {
    
    @Builder.Default
    private int connectionTimeout = 5000;
    
    @Builder.Default
    private int readTimeout = 5000;
    
    @Builder.Default
    private int maxRetries = 3;
    
    @Builder.Default
    private long retryBackoffMs = 1000;
    
    @Builder.Default
    private boolean enableCircuitBreaker = false;
    
    @Builder.Default
    private int maxConnections = 100;
    
    @Builder.Default
    private int maxConnectionsPerRoute = 20;
    
    /**
     * Configuração padrão
     */
    public static ApiConfig defaultConfig() {
        return ApiConfig.builder().build();
    }
    
    /**
     * Configuração otimizada para produção
     */
    public static ApiConfig productionConfig() {
        return ApiConfig.builder()
                .connectionTimeout(3000)
                .readTimeout(3000)
                .maxRetries(2)
                .enableCircuitBreaker(true)
                .maxConnections(200)
                .build();
    }
}