package com.example.employeemanagement.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration for Spring WebClient.
 * Sets up custom buffer sizing to handle large JSON responses (e.g. 3000 Solr documents).
 */
@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient() {
        // Configure 32 MB max in-memory buffer for large Solr payloads
        ExchangeStrategies exchangeStrategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(32 * 1024 * 1024))
                .build();

        return WebClient.builder()
                .exchangeStrategies(exchangeStrategies)
                .build();
    }
}
