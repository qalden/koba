package tz.co.kobatrust.identity_group.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.WebFilter;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * Configuration for structured JSON logging with MDC (Mapped Diagnostic Context).
 * Provides:
 * - Trace ID generation and propagation
 * - Group context tracking in logs
 * - Correlation ID for distributed tracing
 *
 * For WebFlux applications, uses WebFilter to add MDC context to all requests.
 * MDC values are propagated in log output and response headers.
 */
@Configuration
public class LoggingConfig {

    /**
     * WebFilter to add correlation IDs and group context to MDC for all requests.
     * This enables structured logging with traceId and groupId in all log messages.
     * Compatible with Spring WebFlux (reactive).
     */
    @Bean
    public WebFilter mdcWebFilter() {
        return (exchange, chain) -> {
            // Generate or extract trace ID
            String traceId = exchange.getRequest().getHeaders().getFirst("X-Trace-ID");
            if (traceId == null || traceId.isBlank()) {
                traceId = UUID.randomUUID().toString();
            }
            MDC.put("traceId", traceId);

            // Extract or generate correlation ID
            String correlationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }
            MDC.put("correlationId", correlationId);

            // Extract group ID from request parameter or header if present
            String groupId = exchange.getRequest().getQueryParams().getFirst("groupId");
            if (groupId == null || groupId.isBlank()) {
                groupId = exchange.getRequest().getHeaders().getFirst("X-Group-ID");
            }
            if (groupId != null && !groupId.isBlank()) {
                MDC.put("groupId", groupId);
            }

            // Add response headers for trace propagation
            exchange.getResponse().getHeaders().add("X-Trace-ID", traceId);
            exchange.getResponse().getHeaders().add("X-Correlation-ID", correlationId);

            return chain.filter(exchange)
                .doFinally(signalType -> {
                    // Clean up MDC to prevent memory leaks
                    MDC.clear();
                });
        };
    }
}
