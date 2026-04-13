package com.example.currency_quote_aggregator.models;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@RequiredArgsConstructor
public enum Currency {
    
    // Principais moedas suportadas pela FxRatesAPI
    USD("Dólar Americano", 1.0),
    EUR("Euro", 0.92),
    GBP("Libra Esterlina", 0.79),
    JPY("Iene Japonês", 149.5),
    BRL("Real Brasileiro", 5.12),
    AUD("Dólar Australiano", 1.52),
    CAD("Dólar Canadense", 1.36),
    CHF("Franco Suíço", 0.88),
    CNY("Yuan Chinês", 7.24),
    INR("Rupia Indiana", 83.5);
    
    private final String description;
    private final double approximateRate;  // Aproximado em relação ao USD
    
    private static final Map<String, Currency> BY_CODE = 
            Arrays.stream(values())
                    .collect(Collectors.toMap(Enum::name, c -> c));
    
    public static Currency fromCode(String code) {
        Currency currency = BY_CODE.get(code.toUpperCase());
        if (currency == null) {
            throw new IllegalArgumentException("Moeda não suportada: " + code);
        }
        return currency;
    }
    
    public static boolean isSupported(String code) {
        return BY_CODE.containsKey(code.toUpperCase());
    }
    
    public static String[] getSupportedCurrencies() {
        return Arrays.stream(values())
                .map(Enum::name)
                .toArray(String[]::new);
    }
}