package tz.co.kobatrust.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration for WebClient used in BFF services.
 *
 * Provides a reactive HTTP client for inter-service communication
 * within the gateway (BFF).
 */
@Configuration
public final class WebClientConfig {

    /**
     * Create WebClient bean for inter-service calls.
     * Uses load balancing via Eureka discovery.
     *
     * @param builder the WebClient builder
     * @return configured WebClient
     */
    @Bean
    public WebClient webClient(final WebClient.Builder builder) {
        return builder
            .baseUrl("http://localhost:8085")  // reconciliation-service default
            .build();
    }
}
