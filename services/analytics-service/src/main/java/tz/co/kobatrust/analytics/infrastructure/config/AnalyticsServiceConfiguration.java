package tz.co.kobatrust.analytics.infrastructure.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Configuration
public class AnalyticsServiceConfiguration {

	private static final Logger logger = LoggerFactory.getLogger(AnalyticsServiceConfiguration.class);
	private static final String TRACE_ID_HEADER = "X-Trace-ID";
	private static final String MDC_TRACE_ID_KEY = "X-Trace-ID";

	@Bean
	public WebClient webClient(WebClient.Builder builder) {
		HttpClient httpClient = HttpClient.create(
				ConnectionProvider.builder("analytics-connection-pool")
					.maxConnections(100)
					.maxIdleTime(java.time.Duration.ofSeconds(60))
					.build()
			)
			.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000)
			.option(ChannelOption.SO_KEEPALIVE, true)
			.responseTimeout(java.time.Duration.ofSeconds(30))
			.doOnConnected(connection ->
				connection
					.addHandlerLast(new ReadTimeoutHandler(30, TimeUnit.SECONDS))
					.addHandlerLast(new WriteTimeoutHandler(30, TimeUnit.SECONDS))
			);

		return builder
			.clientConnector(new ReactorClientHttpConnector(httpClient))
			.defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
			.defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
			.defaultHeader(HttpHeaders.USER_AGENT, "analytics-service/1.0.0")
			.filter(traceIdPropagationFilter())
			.build();
	}

	/**
	 * Propagates trace ID from MDC to outbound HTTP requests.
	 * Reads X-Trace-ID from MDC, adds it to request headers.
	 * Falls back to UUID.randomUUID() if no trace in MDC.
	 * Preserves trace ID across reactive boundary.
	 */
	private ExchangeFilterFunction traceIdPropagationFilter() {
		return (clientRequest, next) -> {
			String traceId = MDC.get(MDC_TRACE_ID_KEY);

			// Fallback to random UUID if no trace in MDC
			if (traceId == null || traceId.isEmpty()) {
				traceId = UUID.randomUUID().toString();
				MDC.put(MDC_TRACE_ID_KEY, traceId);
				logger.debug("Generated new trace ID (none found in MDC): {}", traceId);
			} else {
				logger.debug("Propagating trace ID from MDC: {}", traceId);
			}

			// Create new request with trace ID header
			final String finalTraceId = traceId;
			ClientRequest filteredRequest = ClientRequest.from(clientRequest)
				.header(TRACE_ID_HEADER, finalTraceId)
				.build();

			// Proceed with the modified request
			return next.exchange(filteredRequest);
		};
	}
}
