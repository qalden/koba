package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;

@Table("approved_overrides")
public class ApprovedOverrideEntity {

    @Id
    private UUID id;

    @Column("group_id")
    private UUID groupId;

    @Column("member_id")
    private UUID memberId;

    @Column("disbursement_amount")
    private BigDecimal disbursementAmount;

    @Column("approved_at")
    private LocalDateTime approvedAt;

    @Column("expires_at")
    private LocalDateTime expiresAt;

    @Column("approved_by")
    private String approvedBy;

    @Column("reason")
    private String reason;

    @Column("status")
    private String status;

    public ApprovedOverrideEntity() {}

    public ApprovedOverrideEntity(
        UUID id,
        UUID groupId,
        UUID memberId,
        BigDecimal disbursementAmount,
        LocalDateTime approvedAt,
        LocalDateTime expiresAt,
        String approvedBy,
        String reason,
        String status
    ) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.disbursementAmount = disbursementAmount;
        this.approvedAt = approvedAt;
        this.expiresAt = expiresAt;
        this.approvedBy = approvedBy;
        this.reason = reason;
        this.status = status;
    }

    public ApprovedOverride toDomain() {
        return ApprovedOverride.reconstitute(
            id,
            groupId,
            memberId,
            disbursementAmount,
            approvedAt,
            expiresAt,
            approvedBy,
            reason,
            status
        );
    }

    public static ApprovedOverrideEntity fromDomain(ApprovedOverride override) {
        return new ApprovedOverrideEntity(
            override.getId(),
            override.getGroupId(),
            override.getMemberId(),
            override.getDisbursementAmount(),
            override.getApprovedAt(),
            override.getExpiresAt(),
            override.getApprovedBy(),
            override.getReason(),
            override.getStatus().name()
        );
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public UUID getMemberId() { return memberId; }
    public BigDecimal getDisbursementAmount() { return disbursementAmount; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public String getApprovedBy() { return approvedBy; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
}
