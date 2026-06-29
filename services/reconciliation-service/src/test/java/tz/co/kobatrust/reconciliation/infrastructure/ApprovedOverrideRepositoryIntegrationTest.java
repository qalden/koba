package tz.co.kobatrust.reconciliation.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.infrastructure.messaging.NoOpEventPublisher;
import tz.co.kobatrust.reconciliation.infrastructure.persistence.ApprovedOverrideRepositoryImpl;

@Testcontainers
@DataR2dbcTest
@Import({ApprovedOverrideRepositoryImpl.class, NoOpEventPublisher.class})
public class ApprovedOverrideRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private ApprovedOverrideRepositoryImpl overrideRepository;

    @Test
    public void saveOverrideAndRetrieveById() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(100_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );

        StepVerifier.create(overrideRepository.save(override)
            .then(overrideRepository.findById(override.getId())))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                assertEquals(groupId, retrieved.get().getGroupId());
                assertEquals(memberId, retrieved.get().getMemberId());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveByGroupIdAndMemberIdReturnsActiveOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ApprovedOverride activeOverride = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(100_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );

        StepVerifier.create(overrideRepository.save(activeOverride)
            .then(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId).collectList()))
            .assertNext(overrides -> {
                assertEquals(1, overrides.size());
                assertEquals(memberId, overrides.get(0).getMemberId());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveByGroupIdAndMemberIdFiltersExpiredOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ApprovedOverride expiredOverride = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().minusMinutes(1),
            "treasurer@test.com",
            "Expired"
        );

        StepVerifier.create(overrideRepository.save(expiredOverride)
            .then(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId).collectList()))
            .assertNext(overrides -> {
                assertEquals(0, overrides.size());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveByGroupIdAndMemberIdFiltersUsedOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ApprovedOverride usedOverride = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(100_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );
        usedOverride.markUsed();

        StepVerifier.create(overrideRepository.save(usedOverride)
            .then(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId).collectList()))
            .assertNext(overrides -> {
                assertEquals(0, overrides.size());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveByGroupIdAndMemberIdReturnsDifferentMembersOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        ApprovedOverride override1 = ApprovedOverride.approveForMember(
            groupId,
            member1,
            BigDecimal.valueOf(100_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency 1"
        );

        ApprovedOverride override2 = ApprovedOverride.approveForMember(
            groupId,
            member2,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency 2"
        );

        StepVerifier.create(overrideRepository.save(override1)
            .then(overrideRepository.save(override2))
            .then(overrideRepository.findActiveByGroupIdAndMemberId(groupId, member1).collectList()))
            .assertNext(overrides -> {
                assertEquals(1, overrides.size());
                assertEquals(member1, overrides.get(0).getMemberId());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveByGroupIdAndMemberIdReturnsEmptyWhenNoActiveOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        StepVerifier.create(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId).collectList())
            .assertNext(overrides -> {
                assertEquals(0, overrides.size());
            })
            .verifyComplete();
    }

    @Test
    public void multipleActiveOverridesReturnedInExpiryOrder() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ApprovedOverride override1 = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(100_000),
            LocalDateTime.now().plusHours(2),
            "treasurer@test.com",
            "Emergency 1"
        );

        ApprovedOverride override2 = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency 2"
        );

        StepVerifier.create(overrideRepository.save(override1)
            .then(overrideRepository.save(override2))
            .then(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId).collectList()))
            .assertNext(overrides -> {
                assertEquals(2, overrides.size());
                // Should be ordered by expiry time (earliest first)
                assertTrue(overrides.get(0).getExpiresAt().isBefore(overrides.get(1).getExpiresAt()));
            })
            .verifyComplete();
    }

    @Test
    public void saveOverridePreservesAllFields() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(75_000);
        LocalDateTime expiry = LocalDateTime.now().plusHours(2);
        String approver = "treasurer@test.com";
        String reason = "Emergency loan";

        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            amount,
            expiry,
            approver,
            reason
        );

        StepVerifier.create(overrideRepository.save(override)
            .then(overrideRepository.findById(override.getId())))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                var retrieved_override = retrieved.get();
                assertEquals(groupId, retrieved_override.getGroupId());
                assertEquals(memberId, retrieved_override.getMemberId());
                assertEquals(0, amount.compareTo(retrieved_override.getDisbursementAmount()));
                assertEquals(approver, retrieved_override.getApprovedBy());
                assertEquals(reason, retrieved_override.getReason());
            })
            .verifyComplete();
    }
}
