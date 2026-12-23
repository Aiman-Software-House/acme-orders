package com.acme.orders.config;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "acme")
public record AcmeProperties(Tax tax, Cors cors) {

  public record Tax(BigDecimal rate) {}

  public record Cors(List<String> allowedOrigins) {}
}
