package com.estimateai.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Bean
    public RestClient aiRestClient(AppProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.ai().baseUrl())
                .defaultHeader("X-Internal-Token", properties.ai().secret() == null ? "" : properties.ai().secret())
                .build();
    }
}
