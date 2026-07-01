package tz.co.kobatrust.identity_group.domain.aggregate;

import tz.co.kobatrust.identity_group.domain.event.DomainEvent;
import tz.co.kobatrust.identity_group.domain.event.GroupCreated;
import tz.co.kobatrust.identity_group.domain.event.GroupRulesUpdated;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import tz.co.kobatrust.identity_group.domain.value.GroupStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Group {
    private final UUID id;
    private final String name;
    private GroupRules rules;
    private int memberCount;
    private final LocalDateTime createdDate;
    private GroupStatus status;
    private List<DomainEvent> domainEvents;

    private Group(UUID id, String name, GroupRules rules, int memberCount, LocalDateTime createdDate, GroupStatus status) {
        this.id = id;
        this.name = name;
        this.rules = rules;
        this.memberCount = memberCount;
        this.createdDate = createdDate;
        this.status = status;
        this.domainEvents = new ArrayList<>();
    }

    public static Group create(String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                               BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Group name cannot be null or blank");
        }

        GroupRules rules = GroupRules.create(contributionAmount, interestRatePercent, penaltyPercentPerCycle, cycleDays, loanLimit);

        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        Group group = new Group(id, name, rules, 0, now, GroupStatus.ACTIVE);
        group.recordEvent(new GroupCreated(id, name, contributionAmount, interestRatePercent));
        return group;
    }

    public static Group reconstitute(UUID id, String name, GroupRules rules, int memberCount, LocalDateTime createdDate, GroupStatus status) {
        if (id == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Group name cannot be null or blank");
        if (rules == null) throw new IllegalArgumentException("GroupRules cannot be null");
        if (memberCount < 0) throw new IllegalArgumentException("Member count cannot be negative");
        if (createdDate == null) throw new IllegalArgumentException("Created date cannot be null");
        if (status == null) throw new IllegalArgumentException("Status cannot be null");

        return new Group(id, name, rules, memberCount, createdDate, status);
    }

    /**
     * Updates group rules and emits a GroupRulesUpdated event.
     * Validates the new rules before applying.
     */
    public void updateRules(GroupRules newRules) {
        if (newRules == null) {
            throw new IllegalArgumentException("New rules cannot be null");
        }
        if (newRules.equals(this.rules)) {
            throw new IllegalArgumentException("New rules are identical to current rules");
        }

        GroupRules previousRules = this.rules;
        this.rules = newRules;
        recordEvent(new GroupRulesUpdated(this.id, this.name, previousRules, newRules));
    }

    public void incrementMemberCount() {
        this.memberCount++;
    }

    public void decrementMemberCount() {
        if (this.memberCount > 0) {
            this.memberCount--;
        }
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public GroupRules getRules() { return rules; }
    public int getMemberCount() { return memberCount; }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public GroupStatus getStatus() { return status; }

    // Convenience accessors for backward compatibility
    public BigDecimal getContributionAmount() { return rules.getContributionAmount(); }
    public BigDecimal getInterestRatePercent() { return rules.getInterestRatePercent(); }
    public BigDecimal getPenaltyPercentPerCycle() { return rules.getPenaltyPercentPerCycle(); }
    public int getCycleDays() { return rules.getCycleDays(); }
    public BigDecimal getLoanLimit() { return rules.getLoanLimit(); }

    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }
    public void clearDomainEvents() { domainEvents.clear(); }
    private void recordEvent(DomainEvent event) { domainEvents.add(event); }
}
