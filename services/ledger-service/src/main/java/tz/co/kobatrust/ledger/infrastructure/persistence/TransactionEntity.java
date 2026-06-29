package tz.co.kobatrust.ledger.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@Table("transactions")
public class TransactionEntity {

    @Id
    private UUID id;

    @Column("member_id")
    private UUID memberId;

    @Column("group_id")
    private UUID groupId;

    @Column("amount")
    private BigDecimal amount;

    @Column("type")
    private String type;

    @Column("status")
    private String status;

    @Column("recorded_date")
    private LocalDate recordedDate;

    public TransactionEntity() {}

    public TransactionEntity(UUID id, UUID memberId, UUID groupId, BigDecimal amount, String type, String status, LocalDate recordedDate) {
        this.id = id;
        this.memberId = memberId;
        this.groupId = groupId;
        this.amount = amount;
        this.type = type;
        this.status = status;
        this.recordedDate = recordedDate;
    }

    public Transaction toDomain() {
        return Transaction.reconstitute(
            id,
            memberId,
            groupId,
            Money.of(amount),
            TransactionType.valueOf(type),
            TransactionStatus.valueOf(status),
            recordedDate
        );
    }

    public static TransactionEntity fromDomain(Transaction transaction) {
        return new TransactionEntity(
            transaction.getId(),
            transaction.getMemberId(),
            transaction.getGroupId(),
            transaction.getAmount().getAmount(),
            transaction.getType().name(),
            transaction.getStatus().name(),
            transaction.getRecordedDate()
        );
    }

    public UUID getId() { return id; }
    public UUID getMemberId() { return memberId; }
    public UUID getGroupId() { return groupId; }
    public BigDecimal getAmount() { return amount; }
    public String getType() { return type; }
    public String getStatus() { return status; }
    public LocalDate getRecordedDate() { return recordedDate; }
}
