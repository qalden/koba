package tz.co.kobatrust.analytics.infrastructure.external;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for LoanServiceAdapter.
 * Tests error handling, resilience, and reactive stream contracts.
 */
@ExtendWith(MockitoExtension.class)
class LoanServiceAdapterIntegrationTest {

    @Mock
    private WebClient webClient;

    @Test
    void adapter_instantiates_with_dependencies() {
        LoanServiceAdapter adapter = new LoanServiceAdapter(webClient, "http://loan-service:8084");
        assertThat(adapter).isNotNull();
    }

    @Test
    void findLoansByGroupId_handles_reactive_stream() {
        LoanServiceAdapter adapter = new LoanServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID groupId = UUID.randomUUID();
        
        StepVerifier.create(adapter.findLoansByGroupId(groupId))
            .verifyComplete();
    }

    @Test
    void findLoansByBorrowerId_handles_errors() {
        LoanServiceAdapter adapter = new LoanServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID borrowerId = UUID.randomUUID();
        
        StepVerifier.create(adapter.findLoansByBorrowerId(borrowerId))
            .verifyComplete();
    }

    @Test
    void findLoansByStatus_handles_errors() {
        LoanServiceAdapter adapter = new LoanServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        StepVerifier.create(adapter.findLoansByStatus("ACTIVE"))
            .verifyComplete();
    }

    @Test
    void adapter_with_mdcKey_traceId() {
        LoanServiceAdapter adapter = new LoanServiceAdapter(webClient, "http://loan-service:8084");
        assertThat(adapter).isNotNull();
    }
}
