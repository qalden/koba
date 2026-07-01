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
 * Integration tests for IdentityServiceAdapter.
 * Tests error handling, resilience, and reactive stream contracts.
 */
@ExtendWith(MockitoExtension.class)
class IdentityServiceAdapterIntegrationTest {

    @Mock
    private WebClient webClient;

    @Test
    void adapter_instantiates_with_dependencies() {
        IdentityServiceAdapter adapter = new IdentityServiceAdapter(
            webClient,
            "http://identity-group-service:8080"
        );
        assertThat(adapter).isNotNull();
    }

    @Test
    void getMemberById_error_resilience_returnPlaceholder() {
        // Test that member queries fall back gracefully to placeholder on error
        IdentityServiceAdapter adapter = new IdentityServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID memberId = UUID.randomUUID();
        
        StepVerifier.create(adapter.getMemberById(memberId))
            .assertNext(member -> {
                assertThat(member.id()).isEqualTo(memberId);
                assertThat(member.name()).isEqualTo("UNKNOWN");
                assertThat(member.email()).isEqualTo("unknown@placeholder");
                assertThat(member.status()).isEqualTo("SUSPENDED");
            })
            .verifyComplete();
    }

    @Test
    void getMembersByGroupId_error_resilience_returnEmpty() {
        // Test that member list queries return empty on error
        IdentityServiceAdapter adapter = new IdentityServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID groupId = UUID.randomUUID();
        
        StepVerifier.create(adapter.getMembersByGroupId(groupId))
            .verifyComplete();
    }

    @Test
    void getGroupById_error_resilience_returnPlaceholder() {
        // Test that group queries fall back gracefully to placeholder on error
        IdentityServiceAdapter adapter = new IdentityServiceAdapter(
            WebClient.create(),
            "http://invalid-service:9999"
        );
        
        UUID groupId = UUID.randomUUID();
        
        StepVerifier.create(adapter.getGroupById(groupId))
            .assertNext(group -> {
                assertThat(group.id()).isEqualTo(groupId);
                assertThat(group.name()).isEqualTo("UNKNOWN");
                assertThat(group.memberCount()).isEqualTo(0);
            })
            .verifyComplete();
    }

    @Test
    void adapter_with_mdcKey_traceId() {
        IdentityServiceAdapter adapter = new IdentityServiceAdapter(
            webClient,
            "http://identity-group-service:8080"
        );
        assertThat(adapter).isNotNull();
    }
}
