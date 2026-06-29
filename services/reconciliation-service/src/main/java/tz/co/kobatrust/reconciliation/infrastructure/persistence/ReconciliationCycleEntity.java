package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;

@Table("reconciliation_cycles")
public class ReconciliationCycleEntity {

    @Id
    private UUID id;

    @Column("group_id")
    private UUID groupId;

    @Column("book_balance")
    private BigDecimal bookBalance;

    @Column("external_balance")
    private BigDecimal externalBalance;

    @Column("variance")
    private BigDecimal variance;

    @Column("status")
    private String status;

    @Column("synced_at")
    private LocalDateTime syncedAt;

    @Column("resolved_at")
    private LocalDateTime resolvedAt;

    @Column("resolution_notes")
    private String resolutionNotes;

    public ReconciliationCycleEntity() {}

    public ReconciliationCycleEntity(
        UUID id,
        UUID groupId,
        BigDecimal bookBalance,
        BigDecimal externalBalance,
        BigDecimal variance,
        String status,
        LocalDateTime syncedAt,
        LocalDateTime resolvedAt,
        String resolutionNotes
    ) {
        this.id = id;
        this.groupId = groupId;
        this.bookBalance = bookBalance;
        this.externalBalance = externalBalance;
        this.variance = variance;
        this.status = status;
        this.syncedAt = syncedAt;
        this.resolvedAt = resolvedAt;
        this.resolutionNotes = resolutionNotes;
    }

    public ReconciliationCycle toDomain() {
        return ReconciliationCycle.reconstitute(
            id,
            groupId,
            bookBalance,
            externalBalance,
            variance,
            status,
            syncedAt,
            resolvedAt,
            resolutionNotes
        );
    }

    public static ReconciliationCycleEntity fromDomain(ReconciliationCycle cycle) {
        return new ReconciliationCycleEntity(
            cycle.getId(),
            cycle.getGroupId(),
            cycle.getBookBalance(),
            cycle.getExternalBalance(),
            cycle.getVariance(),
            cycle.getStatus().name(),
            cycle.getSyncedAt(),
            cycle.getResolvedAt(),
            cycle.getResolutionNotes()
        );
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public BigDecimal getBookBalance() { return bookBalance; }
    public BigDecimal getExternalBalance() { return externalBalance; }
    public BigDecimal getVariance() { return variance; }
    public String getStatus() { return status; }
    public LocalDateTime getSyncedAt() { return syncedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public String getResolutionNotes() { return resolutionNotes; }
}
