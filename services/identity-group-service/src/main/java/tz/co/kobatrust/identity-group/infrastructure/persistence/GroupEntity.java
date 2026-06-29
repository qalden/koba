package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Table("groups")
public class GroupEntity {
    @Id private UUID id;
    @Column("name") private String name;
    @Column("contribution_amount") private BigDecimal contributionAmount;
    @Column("interest_rate_percent") private BigDecimal interestRatePercent;
    @Column("cycle_days") private Integer cycleDays;
    @Column("penalty_percent_per_cycle") private BigDecimal penaltyPercentPerCycle;
    @Column("loan_limit") private BigDecimal loanLimit;
    @Column("created_at") private Instant createdAt;

    public GroupEntity() {}

    public GroupEntity(UUID id, String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                      Integer cycleDays, BigDecimal penaltyPercentPerCycle, BigDecimal loanLimit, Instant createdAt) {
        this.id = id; this.name = name; this.contributionAmount = contributionAmount;
        this.interestRatePercent = interestRatePercent; this.cycleDays = cycleDays;
        this.penaltyPercentPerCycle = penaltyPercentPerCycle; this.loanLimit = loanLimit; this.createdAt = createdAt;
    }

    public static GroupEntity fromDomain(Group group) {
        return new GroupEntity(group.getId(), group.getName(), group.getContributionAmount(),
            group.getInterestRatePercent(), group.getCycleDays(),
            group.getPenaltyPercentPerCycle(), group.getLoanLimit(), Instant.now());
    }

    public Group toDomain() {
        return Group.reconstitute(id, name, contributionAmount, interestRatePercent, penaltyPercentPerCycle, cycleDays, loanLimit);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getContributionAmount() { return contributionAmount; }
    public void setContributionAmount(BigDecimal contributionAmount) { this.contributionAmount = contributionAmount; }
    public BigDecimal getInterestRatePercent() { return interestRatePercent; }
    public void setInterestRatePercent(BigDecimal interestRatePercent) { this.interestRatePercent = interestRatePercent; }
    public Integer getCycleDays() { return cycleDays; }
    public void setCycleDays(Integer cycleDays) { this.cycleDays = cycleDays; }
    public BigDecimal getPenaltyPercentPerCycle() { return penaltyPercentPerCycle; }
    public void setPenaltyPercentPerCycle(BigDecimal penaltyPercentPerCycle) { this.penaltyPercentPerCycle = penaltyPercentPerCycle; }
    public BigDecimal getLoanLimit() { return loanLimit; }
    public void setLoanLimit(BigDecimal loanLimit) { this.loanLimit = loanLimit; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
