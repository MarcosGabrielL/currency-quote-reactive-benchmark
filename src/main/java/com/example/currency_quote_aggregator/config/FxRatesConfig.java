package com.example.currency_quote_aggregator.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "fxrates.api")
public class FxRatesConfig {
    
    private String baseUrl = "https://fxratesapi.com";
    private String key = "";
    private int timeoutSeconds = 10;
    
    public boolean hasApiKey() {
        return key != null && !key.isBlank();
    }
    
    /**
     * Constrói URL com autenticação (se houver chave)
     */
    public String buildUrl(String endpoint) {
        StringBuilder url = new StringBuilder(baseUrl);
        if (!endpoint.startsWith("/")) {
            url.append("/");
        }
        url.append(endpoint);
        
        if (hasApiKey()) {
            url.append(endpoint.contains("?") ? "&" : "?");
            url.append("api_key=").append(key);
        }
        
        return url.toString();
    }
}