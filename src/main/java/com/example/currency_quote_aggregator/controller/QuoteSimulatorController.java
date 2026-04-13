package com.example.currency_quote_aggregator.controller;
 
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.currency_quote_aggregator.client.FxRatesApiClient;
import com.example.currency_quote_aggregator.models.Currency;
import com.example.currency_quote_aggregator.models.Quote;
import com.example.currency_quote_aggregator.models.QuoteProvider;

import reactor.core.publisher.Mono;

import java.io.Serializable;
import java.util.Map;

/**
 * Endpoints que simulam 3 APIs diferentes de cotação
 * Na prática, todos chamam a FxRatesAPI com parâmetros diferentes
 */
@Slf4j
@RestController
@RequestMapping("/simulator")
@RequiredArgsConstructor
public class QuoteSimulatorController {
    
    private final FxRatesApiClient apiClient;
    
    /**
     * Simula API 1: Brasil Câmbio
     */
    @GetMapping("/api1/{currency}")
    public ResponseEntity<Map<String, Object>> simulateApi1(@PathVariable String currency) {
        log.info("📞 API 1 (Brasil Câmbio) chamada para {}", currency);
        
        Quote quote = apiClient.fetchQuoteBlocking(QuoteProvider.BRASIL_CAMBIO, currency);
        
        return ResponseEntity.ok(Map.of(
                "provider", "Brasil Câmbio",
                "currency", currency,
                "rate", quote.getValue(),
                "timestamp", quote.getTimestamp(),
                "success", quote.getSuccess()
        ));
    }
    
    /**
     * Simula API 2: Exchange Now
     */
    @GetMapping("/api2/{currency}")
    public Mono<Map<String, Object>> simulateApi2(@PathVariable String currency) {
        log.info("📞 API 2 (Exchange Now) chamada para {}", currency);
        
        return apiClient.fetchQuoteReactive(QuoteProvider.EXCHANGE_NOW, currency)
                .map(quote -> Map.of(
                        "provider", "Exchange Now",
                        "currency", currency,
                        "rate", quote.getValue(),
                        "timestamp", quote.getTimestamp(),
                        "success", quote.getSuccess()
                ));
    }
    
    /**
     * Simula API 3: Currency Hub
     */
    @GetMapping("/api3/{currency}")
    public Mono<Map<String, Object>> simulateApi3(@PathVariable String currency) {
        log.info("📞 API 3 (Currency Hub) chamada para {}", currency);
        
        return apiClient.fetchQuoteReactive(QuoteProvider.CURRENCY_HUB, currency)
                .map(quote -> Map.of(
                        "provider", "Currency Hub",
                        "currency", currency,
                        "rate", quote.getValue(),
                        "timestamp", quote.getTimestamp(),
                        "success", quote.getSuccess()
                ));
    }
    
    /**
     * Endpoint para testar se a API está funcionando
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Serializable>>> healthCheck() {
        return apiClient.getApiMetadata()
                .map(response -> {
                    boolean success = response.has("success") && 
                                     response.get("success").asBoolean();
                    
                    return ResponseEntity.ok(Map.of(
                            "status", success ? "UP" : "DEGRADED",
                            "api", "FxRatesAPI",
                            "baseUrl", "https://fxratesapi.com",
                            "supportedCurrencies", Currency.getSupportedCurrencies(),
                            "timestamp", response.get("timestamp").asText()
                    ));
                })
                .onErrorReturn(ResponseEntity.status(503).body(Map.of(
                        "status", "DOWN",
                        "error", "API indisponível"
                )));
    }
    
    /**
     * Lista moedas suportadas
     */
    @GetMapping("/currencies")
    public ResponseEntity<Map<String, Object>> getSupportedCurrencies() {
        return ResponseEntity.ok(Map.of(
                "currencies", Currency.getSupportedCurrencies(),
                "count", Currency.getSupportedCurrencies().length
        ));
    }
}