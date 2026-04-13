package com.example.currency_quote_aggregator.client;
 
import com.example.currency_quote_aggregator.config.FxRatesConfig;
import com.example.currency_quote_aggregator.models.Currency;
import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.models.QuoteProvider;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cliente para consumir a FxRatesAPI real
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FxRatesApiClient {
    
    private final FxRatesConfig config;
    private final RestTemplate restTemplate;
    private final WebClient webClient;
    
    // Cache simples para evitar chamadas excessivas (respeitando rate limits)
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 60_000; // 60 segundos (mesmo que atualização da API)
    
    /**
     * Busca cotação de forma bloqueante (RestTemplate)
     */
    public Quote fetchQuoteBlocking(QuoteProvider provider, String currency) {
        long startTime = System.currentTimeMillis();
        
        try {
            String url = buildProviderUrl(provider, currency);
            log.info("🔴 [BLOQUEANTE] Chamando {}: {}", provider.getDisplayName(), url);
            
            JsonNode response = restTemplate.getForObject(url, JsonNode.class);
            double rate = extractRate(response, currency);
            
            long responseTime = System.currentTimeMillis() - startTime;
            log.info("✅ [BLOQUEANTE] {} respondeu em {}ms - Taxa: {}", 
                     provider.getDisplayName(), responseTime, rate);
            
            return Quote.builder()
                    .provider(provider)
                    .currency(currency)
                    .value(rate)
                    .timestamp(LocalDateTime.now())
                    .responseTimeMs(responseTime)
                    .success(true)
                    .build();
                    
        } catch (Exception e) {
            long responseTime = System.currentTimeMillis() - startTime;
            log.error("❌ [BLOQUEANTE] {} falhou em {}ms: {}", 
                      provider.getDisplayName(), responseTime, e.getMessage());
            
            return Quote.builder()
                    .provider(provider)
                    .currency(currency)
                    .value(0.0)
                    .timestamp(LocalDateTime.now())
                    .responseTimeMs(responseTime)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }
    
    /**
     * Busca cotação de forma reativa (WebClient)
     */
    public Mono<Quote> fetchQuoteReactive(QuoteProvider provider, String currency) {
        long startTime = System.currentTimeMillis();
        String url = buildProviderUrl(provider, currency);
        
        log.info("🔵 [REATIVO] Chamando {}: {}", provider.getDisplayName(), url);
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .map(response -> {
                    double rate = extractRate(response, currency);
                    long responseTime = System.currentTimeMillis() - startTime;
                    
                    log.info("✅ [REATIVO] {} respondeu em {}ms - Taxa: {}", 
                             provider.getDisplayName(), responseTime, rate);
                    
                    return Quote.builder()
                            .provider(provider)
                            .currency(currency)
                            .value(rate)
                            .timestamp(LocalDateTime.now())
                            .responseTimeMs(responseTime)
                            .success(true)
                            .build();
                })
                .onErrorResume(e -> {
                    long responseTime = System.currentTimeMillis() - startTime;
                    log.error("❌ [REATIVO] {} falhou em {}ms: {}", 
                              provider.getDisplayName(), responseTime, e.getMessage());
                    
                    return Mono.just(Quote.builder()
                            .provider(provider)
                            .currency(currency)
                            .value(0.0)
                            .timestamp(LocalDateTime.now())
                            .responseTimeMs(responseTime)
                            .success(false)
                            .errorMessage(e.getMessage())
                            .build());
                });
    }
    
    /**
     * Constrói URL específica para cada "provedor" (moeda base diferente)
     */
    private String buildProviderUrl(QuoteProvider provider, String targetCurrency) {
        // Cada "provedor" usa uma moeda base diferente
        String baseCurrency = switch (provider) {
            case BRASIL_CAMBIO -> "USD";
            case EXCHANGE_NOW -> "EUR";
            case CURRENCY_HUB -> "GBP";
        };
        
        // Se a moeda alvo é igual à base, inverte
        String symbols = targetCurrency;
        if (targetCurrency.equals(baseCurrency)) {
            symbols = "USD"; // fallback para USD
        }
        
        String endpoint = String.format("/latest?base=%s&symbols=%s", baseCurrency, symbols);
        return config.buildUrl(endpoint);
    }
    
    /**
     * Extrai a taxa de câmbio da resposta JSON
     */
    private double extractRate(JsonNode response, String currency) {
        try {
            // Verifica se a resposta contém sucesso
            if (response.has("success") && !response.get("success").asBoolean()) {
                log.warn("API reportou falha: {}", 
                         response.has("error") ? response.get("error").asText() : "Erro desconhecido");
                return 0.0;
            }
            
            // Acessa o nó "rates"
            JsonNode rates = response.get("rates");
            if (rates == null) {
                log.warn("Resposta não contém 'rates'");
                return 0.0;
            }
            
            // Pega o primeiro valor disponível (já que filtramos por symbols)
            return rates.fields().next().getValue().asDouble();
            
        } catch (Exception e) {
            log.error("Erro ao extrair taxa: {}", e.getMessage());
            return 0.0;
        }
    }
    
    /**
     * Entrada de cache para evitar chamadas excessivas
     */
    private static class CacheEntry {
        private final double value;
        private final long timestamp;
        
        CacheEntry(double value) {
            this.value = value;
            this.timestamp = System.currentTimeMillis();
        }
        
        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_TTL_MS;
        }
        
        double getValue() {
            return value;
        }
    }
    
    /**
     * Valida se a moeda é suportada pela API
     */
    public boolean isCurrencySupported(String currency) {
        return Currency.isSupported(currency);
    }
    
    /**
     * Obtém metadados da API (para informações)
     */
    public Mono<JsonNode> getApiMetadata() {
        String url = config.buildUrl("/latest?base=USD");
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(JsonNode.class);
    }
}