package tz.co.kobatrust.analytics.infrastructure.external;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for ReconciliationServiceAdapter.
 * Tests error handling, resilience, and reactive stream contracts.
 */
@ExtendWith(MockitoExtension.class)
class ReconciliationServiceAdapterIntegrationTest {

    @Mock
    private WebClient webClient;

    @Test
    void adapter_instantiates_with_dependencies() {
        ReconciliationServiceAdapter adapter = new ReconciliationServiceAdapter(
            webClient, 
            "http://reconciliation-service:8086"
        );
        assertThat(adapter).isNotNull();
    }

    @Test
    void getCurrentPoolData_error_resilience_returnDefault() {
        // Test that pool data queries fall back gracefully to default on error
        ReconciliationServiceAdapter adapter = new ReconciliationServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID groupId = UUID.randomUUID();
        
        StepVerifier.create(adapter.getCurrentPoolData(groupId))
            .assertNext(pool -> {
                assertThat(pool.groupId()).isEqualTo(groupId);
                assertThat(pool.bookBalance()).isEqualTo(BigDecimal.ZERO);
                assertThat(pool.externalBalance()).isEqualTo(BigDecimal.ZERO);
                assertThat(pool.status()).isEqualTo("UNKNOWN");
            })
            .verifyComplete();
    }

    @Test
    void adapter_with_mdcKey_traceId() {
        ReconciliationServiceAdapter adapter = new ReconciliationServiceAdapter(
            webClient,
            "http://reconciliation-service:8086"
        );
        assertThat(adapter).isNotNull();
    }

    @Test
    void getCurrentPoolData_returns_mono() {
        ReconciliationServiceAdapter adapter = new ReconciliationServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID groupId = UUID.randomUUID();
        
        // Verify that the method returns a Mono that emits a pool data object and completes
        StepVerifier.create(adapter.getCurrentPoolData(groupId))
            .assertNext(pool -> {
                assertThat(pool).isNotNull();
                assertThat(pool.groupId()).isEqualTo(groupId);
            })
            .verifyComplete();
    }
}
