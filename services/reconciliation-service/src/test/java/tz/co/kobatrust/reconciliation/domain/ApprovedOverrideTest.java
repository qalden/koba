package tz.co.kobatrust.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.event.NegativePoolOverrideApproved;
import tz.co.kobatrust.reconciliation.domain.event.NegativePoolOverrideUsed;
import tz.co.kobatrust.reconciliation.domain.value.OverrideStatus;

public class ApprovedOverrideTest {

    private static final UUID GROUP_ID = UUID.randomUUID();
    private static final UUID MEMBER_ID = UUID.randomUUID();
    private static final BigDecimal AMOUNT = BigDecimal.valueOf(100_000);
    private static final String APPROVER = "treasurer@kobatrust.tz";
    private static final LocalDateTime EXPIRES_IN_1_HOUR = LocalDateTime.now().plusHours(1);

    @Test
    public void approveForMemberCreatesActiveOverride() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Emergency disbursement"
        );

        assertEquals(GROUP_ID, override.getGroupId());
        assertEquals(MEMBER_ID, override.getMemberId());
        assertEquals(0, AMOUNT.compareTo(override.getDisbursementAmount()));
        assertEquals(OverrideStatus.ACTIVE, override.getStatus());
        assertNotNull(override.getApprovedAt());
    }

    @Test
    public void approveForMemberEmitsNegativePoolOverrideApprovedEvent() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Emergency disbursement"
        );

        assertEquals(1, override.getDomainEvents().size());
        assertTrue(override.getDomainEvents().get(0) instanceof NegativePoolOverrideApproved);
        NegativePoolOverrideApproved event = (NegativePoolOverrideApproved) override.getDomainEvents().get(0);
        assertEquals(GROUP_ID, event.getGroupId());
        assertEquals(MEMBER_ID, event.getMemberId());
        assertEquals(0, AMOUNT.compareTo(event.getAmount()));
    }

    @Test
    public void isActiveReturnsTrueForActiveNotExpired() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );

        assertTrue(override.isActive());
    }

    @Test
    public void isActiveReturnsFalseForExpired() {
        // Create an override in the past using reconstitute to test expired state
        ApprovedOverride override = ApprovedOverride.reconstitute(
            UUID.randomUUID(),
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            LocalDateTime.now().minusHours(2),
            LocalDateTime.now().minusHours(1),
            APPROVER,
            "Test",
            "ACTIVE"
        );

        assertFalse(override.isActive());
    }

    @Test
    public void isExpiredDetectsExpiredOverride() {
        // Create an override in the past using reconstitute to test expired state
        ApprovedOverride override = ApprovedOverride.reconstitute(
            UUID.randomUUID(),
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            LocalDateTime.now().minusMinutes(5),
            LocalDateTime.now().minusMinutes(1),
            APPROVER,
            "Test",
            "ACTIVE"
        );

        assertTrue(override.isExpired());
    }

    @Test
    public void isExpiredDetectsNotExpiredOverride() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );

        assertFalse(override.isExpired());
    }

    @Test
    public void markUsedChangesStatusToUsed() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );

        override.markUsed();

        assertEquals(OverrideStatus.USED, override.getStatus());
    }

    @Test
    public void markUsedEmitsNegativePoolOverrideUsedEvent() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );

        override.markUsed();

        assertEquals(2, override.getDomainEvents().size());
        assertTrue(override.getDomainEvents().get(1) instanceof NegativePoolOverrideUsed);
        NegativePoolOverrideUsed event = (NegativePoolOverrideUsed) override.getDomainEvents().get(1);
        assertEquals(GROUP_ID, event.getGroupId());
        assertEquals(MEMBER_ID, event.getMemberId());
    }

    @Test
    public void markUsedThrowsWhenNotActive() {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );
        override.markUsed();

        assertThrows(
            ApprovedOverride.InvalidOverrideStateException.class,
            override::markUsed
        );
    }

    @Test
    public void approveForMemberThrowsOnZeroAmount() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(
                GROUP_ID,
                MEMBER_ID,
                BigDecimal.ZERO,
                EXPIRES_IN_1_HOUR,
                APPROVER,
                "Test"
            )
        );
    }

    @Test
    public void approveForMemberThrowsOnNegativeAmount() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(
                GROUP_ID,
                MEMBER_ID,
                BigDecimal.valueOf(-1000),
                EXPIRES_IN_1_HOUR,
                APPROVER,
                "Test"
            )
        );
    }

    @Test
    public void approveForMemberThrowsOnExpiryInPast() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(
                GROUP_ID,
                MEMBER_ID,
                AMOUNT,
                LocalDateTime.now().minusHours(1),
                APPROVER,
                "Test"
            )
        );
    }

    @Test
    public void approveForMemberThrowsOnNullFields() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(null, MEMBER_ID, AMOUNT, EXPIRES_IN_1_HOUR, APPROVER, "Test")
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(GROUP_ID, null, AMOUNT, EXPIRES_IN_1_HOUR, APPROVER, "Test")
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovedOverride.approveForMember(GROUP_ID, MEMBER_ID, null, EXPIRES_IN_1_HOUR, APPROVER, "Test")
        );
    }

    @Test
    public void reconstitutesFromPersistenceCorrectly() {
        ApprovedOverride original = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            AMOUNT,
            EXPIRES_IN_1_HOUR,
            APPROVER,
            "Test"
        );

        ApprovedOverride reconstituted = ApprovedOverride.reconstitute(
            original.getId(),
            original.getGroupId(),
            original.getMemberId(),
            original.getDisbursementAmount(),
            original.getApprovedAt(),
            original.getExpiresAt(),
            original.getApprovedBy(),
            original.getReason(),
            original.getStatus().name()
        );

        assertEquals(original.getId(), reconstituted.getId());
        assertEquals(original.getGroupId(), reconstituted.getGroupId());
        assertEquals(original.getMemberId(), reconstituted.getMemberId());
        assertEquals(original.getStatus(), reconstituted.getStatus());
    }
}
