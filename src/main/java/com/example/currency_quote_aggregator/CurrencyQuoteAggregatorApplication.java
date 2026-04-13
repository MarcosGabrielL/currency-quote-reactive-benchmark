package com.example.currency_quote_aggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CurrencyQuoteAggregatorApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(CurrencyQuoteAggregatorApplication.class, args);
        System.out.println("""
                
                ╔═══════════════════════════════════════════════════════════╗
                ║     🚀 Currency Quote Aggregator iniciado com sucesso!    ║
                ║                                                           ║
                ║  📊 Compare performance:                                  ║
                ║     • RestTemplate (Bloqueante): ~9000ms                  ║
                ║     • WebClient (Reativo): ~3000ms                        ║
                ║                                                           ║
                ║  🔗 Endpoints disponíveis em:                             ║
                ║     http://localhost:8080/api/v1/quotes/                  ║
                ╚═══════════════════════════════════════════════════════════╝
                """);
    }
}