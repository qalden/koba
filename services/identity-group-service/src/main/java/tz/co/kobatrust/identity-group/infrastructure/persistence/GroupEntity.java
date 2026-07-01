package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import tz.co.kobatrust.identity_group.domain.value.GroupStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
    @Column("member_count") private Integer memberCount;
    @Column("created_at") private Instant createdAt;
    @Column("status") private String status;

    public GroupEntity() {}

    public GroupEntity(UUID id, String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                      Integer cycleDays, BigDecimal penaltyPercentPerCycle, BigDecimal loanLimit,
                      Integer memberCount, Instant createdAt, String status) {
        this.id = id; this.name = name; this.contributionAmount = contributionAmount;
        this.interestRatePercent = interestRatePercent; this.cycleDays = cycleDays;
        this.penaltyPercentPerCycle = penaltyPercentPerCycle; this.loanLimit = loanLimit;
        this.memberCount = memberCount; this.createdAt = createdAt; this.status = status;
    }

    public static GroupEntity fromDomain(Group group) {
        Instant createdAt = group.getCreatedDate()
            .atZone(ZoneId.systemDefault())
            .toInstant();

        return new GroupEntity(
            group.getId(),
            group.getName(),
            group.getContributionAmount(),
            group.getInterestRatePercent(),
            group.getCycleDays(),
            group.getPenaltyPercentPerCycle(),
            group.getLoanLimit(),
            group.getMemberCount(),
            createdAt,
            group.getStatus().getValue()
        );
    }

    public Group toDomain() {
        GroupRules rules = GroupRules.create(
            contributionAmount,
            interestRatePercent,
            penaltyPercentPerCycle,
            cycleDays,
            loanLimit
        );
        LocalDateTime createdDateTime = createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime();
        GroupStatus groupStatus = GroupStatus.fromString(status != null ? status : "ACTIVE");

        return Group.reconstitute(
            id,
            name,
            rules,
            memberCount != null ? memberCount : 0,
            createdDateTime,
            groupStatus
        );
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
    public Integer getMemberCount() { return memberCount; }
    public void setMemberCount(Integer memberCount) { this.memberCount = memberCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
