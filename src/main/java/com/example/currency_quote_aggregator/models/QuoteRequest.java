package com.example.currency_quote_aggregator.models;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para requisição de cotação
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuoteRequest {
    
    @NotBlank(message = "Código da moeda é obrigatório")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Código deve ter 3 letras maiúsculas")
    private String currency;
    
    @Builder.Default
    private Boolean includeDetails = true;
    
    @Builder.Default
    private Integer timeoutSeconds = 10;
    
    /**
     * Normaliza a moeda para uppercase
     */
    public void normalizeCurrency() {
        if (currency != null) {
            this.currency = currency.toUpperCase();
        }
    }
}