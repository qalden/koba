package tz.co.kobatrust.identity_group.domain.aggregate;

import tz.co.kobatrust.identity_group.domain.event.DomainEvent;
import tz.co.kobatrust.identity_group.domain.event.GroupCreated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Group {
    private final UUID id;
    private final String name;
    private final BigDecimal contributionAmount;
    private final BigDecimal interestRatePercent;
    private final BigDecimal penaltyPercentPerCycle;
    private final int cycleDays;
    private final BigDecimal loanLimit;
    private List<DomainEvent> domainEvents;

    private Group(UUID id, String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                  BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        this.id = id;
        this.name = name;
        this.contributionAmount = contributionAmount;
        this.interestRatePercent = interestRatePercent;
        this.penaltyPercentPerCycle = penaltyPercentPerCycle;
        this.cycleDays = cycleDays;
        this.loanLimit = loanLimit;
        this.domainEvents = new ArrayList<>();
    }

    public static Group create(String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                               BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Group name cannot be null or blank");
        }
        if (contributionAmount == null || contributionAmount.signum() <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive");
        }
        if (interestRatePercent == null || interestRatePercent.signum() < 0 ||
            interestRatePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Interest rate must be between 0 and 100");
        }
        if (penaltyPercentPerCycle == null || penaltyPercentPerCycle.signum() < 0 ||
            penaltyPercentPerCycle.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Penalty percent must be between 0 and 100");
        }
        if (cycleDays <= 0) {
            throw new IllegalArgumentException("Cycle days must be positive");
        }
        if (loanLimit == null || loanLimit.signum() <= 0) {
            throw new IllegalArgumentException("Loan limit must be positive");
        }

        UUID id = UUID.randomUUID();
        Group group = new Group(id, name, contributionAmount, interestRatePercent,
                               penaltyPercentPerCycle, cycleDays, loanLimit);
        group.recordEvent(new GroupCreated(id, name, contributionAmount, interestRatePercent));
        return group;
    }

    public static Group reconstitute(UUID id, String name, BigDecimal contributionAmount, BigDecimal interestRatePercent,
                                     BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        if (id == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Group name cannot be null or blank");
        if (contributionAmount == null || contributionAmount.signum() <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive");
        }
        if (interestRatePercent == null || interestRatePercent.signum() < 0 ||
            interestRatePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Interest rate must be between 0 and 100");
        }
        if (penaltyPercentPerCycle == null || penaltyPercentPerCycle.signum() < 0 ||
            penaltyPercentPerCycle.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Penalty percent must be between 0 and 100");
        }
        if (cycleDays <= 0) throw new IllegalArgumentException("Cycle days must be positive");
        if (loanLimit == null || loanLimit.signum() <= 0) throw new IllegalArgumentException("Loan limit must be positive");

        return new Group(id, name, contributionAmount, interestRatePercent,
                        penaltyPercentPerCycle, cycleDays, loanLimit);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getContributionAmount() { return contributionAmount; }
    public BigDecimal getInterestRatePercent() { return interestRatePercent; }
    public BigDecimal getPenaltyPercentPerCycle() { return penaltyPercentPerCycle; }
    public int getCycleDays() { return cycleDays; }
    public BigDecimal getLoanLimit() { return loanLimit; }
    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }
    public void clearDomainEvents() { domainEvents.clear(); }
    private void recordEvent(DomainEvent event) { domainEvents.add(event); }
}
