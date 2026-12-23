package com.acme.orders.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(AcmeProperties.class)
public class WebConfig implements WebMvcConfigurer {

  private final AcmeProperties properties;

  public WebConfig(AcmeProperties properties) {
    this.properties = properties;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    String[] origins =
        properties.cors() != null && properties.cors().allowedOrigins() != null
            ? properties.cors().allowedOrigins().toArray(String[]::new)
            : new String[] {"http://localhost:5173"};

    registry
        .addMapping("/api/**")
        .allowedOrigins(origins)
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("*");
  }
}
