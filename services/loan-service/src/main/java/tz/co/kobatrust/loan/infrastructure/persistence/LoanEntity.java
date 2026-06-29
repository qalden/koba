package tz.co.kobatrust.loan.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@Table("loans")
public class LoanEntity {

    @Id
    private UUID id;

    @Column("borrower_id")
    private UUID borrowerId;

    @Column("group_id")
    private UUID groupId;

    @Column("principal")
    private BigDecimal principal;

    @Column("interest_rate_percent")
    private BigDecimal interestRatePercent;

    @Column("cycle_days")
    private Integer cycleDays;

    @Column("disbursement_date")
    private LocalDate disbursementDate;

    @Column("end_date")
    private LocalDate endDate;

    @Column("penalty_flat_fee")
    private BigDecimal penaltyFlatFee;

    @Column("penalty_percentage")
    private BigDecimal penaltyPercentage;

    @Column("total_interest_due")
    private BigDecimal totalInterestDue;

    @Column("total_penalties_due")
    private BigDecimal totalPenaltiesDue;

    @Column("total_repaid")
    private BigDecimal totalRepaid;

    @Column("status")
    private String status;

    public LoanEntity() {}

    public LoanEntity(
        UUID id,
        UUID borrowerId,
        UUID groupId,
        BigDecimal principal,
        BigDecimal interestRatePercent,
        Integer cycleDays,
        LocalDate disbursementDate,
        LocalDate endDate,
        BigDecimal penaltyFlatFee,
        BigDecimal penaltyPercentage,
        BigDecimal totalInterestDue,
        BigDecimal totalPenaltiesDue,
        BigDecimal totalRepaid,
        String status
    ) {
        this.id = id;
        this.borrowerId = borrowerId;
        this.groupId = groupId;
        this.principal = principal;
        this.interestRatePercent = interestRatePercent;
        this.cycleDays = cycleDays;
        this.disbursementDate = disbursementDate;
        this.endDate = endDate;
        this.penaltyFlatFee = penaltyFlatFee;
        this.penaltyPercentage = penaltyPercentage;
        this.totalInterestDue = totalInterestDue;
        this.totalPenaltiesDue = totalPenaltiesDue;
        this.totalRepaid = totalRepaid;
        this.status = status;
    }

    public Loan toDomain() {
        return Loan.reconstitute(
            id,
            borrowerId,
            groupId,
            new LoanTerms(
                Money.of(principal),
                interestRatePercent,
                cycleDays,
                disbursementDate,
                endDate
            ),
            new PenaltyPolicy(Money.of(penaltyFlatFee), penaltyPercentage),
            Money.of(totalInterestDue),
            Money.of(totalPenaltiesDue),
            Money.of(totalRepaid),
            LoanStatus.valueOf(status)
        );
    }

    public static LoanEntity fromDomain(Loan loan) {
        return new LoanEntity(
            loan.getId(),
            loan.getBorrowerId(),
            loan.getGroupId(),
            loan.getTerms().getPrincipal().getAmount(),
            loan.getTerms().getInterestRatePercent(),
            loan.getTerms().getCycleDays(),
            loan.getTerms().getDisbursementDate(),
            loan.getTerms().getEndDate(),
            loan.getPenaltyPolicy().getFlatFeeAmount().getAmount(),
            loan.getPenaltyPolicy().getPercentageOfPrincipal(),
            loan.getTotalInterestDue().getAmount(),
            loan.getTotalPenaltiesDue().getAmount(),
            loan.getTotalRepaid().getAmount(),
            loan.getStatus().name()
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getBorrowerId() {
        return borrowerId;
    }

    public void setBorrowerId(UUID borrowerId) {
        this.borrowerId = borrowerId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public void setGroupId(UUID groupId) {
        this.groupId = groupId;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public void setPrincipal(BigDecimal principal) {
        this.principal = principal;
    }

    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    public void setInterestRatePercent(BigDecimal interestRatePercent) {
        this.interestRatePercent = interestRatePercent;
    }

    public Integer getCycleDays() {
        return cycleDays;
    }

    public void setCycleDays(Integer cycleDays) {
        this.cycleDays = cycleDays;
    }

    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    public void setDisbursementDate(LocalDate disbursementDate) {
        this.disbursementDate = disbursementDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getPenaltyFlatFee() {
        return penaltyFlatFee;
    }

    public void setPenaltyFlatFee(BigDecimal penaltyFlatFee) {
        this.penaltyFlatFee = penaltyFlatFee;
    }

    public BigDecimal getPenaltyPercentage() {
        return penaltyPercentage;
    }

    public void setPenaltyPercentage(BigDecimal penaltyPercentage) {
        this.penaltyPercentage = penaltyPercentage;
    }

    public BigDecimal getTotalInterestDue() {
        return totalInterestDue;
    }

    public void setTotalInterestDue(BigDecimal totalInterestDue) {
        this.totalInterestDue = totalInterestDue;
    }

    public BigDecimal getTotalPenaltiesDue() {
        return totalPenaltiesDue;
    }

    public void setTotalPenaltiesDue(BigDecimal totalPenaltiesDue) {
        this.totalPenaltiesDue = totalPenaltiesDue;
    }

    public BigDecimal getTotalRepaid() {
        return totalRepaid;
    }

    public void setTotalRepaid(BigDecimal totalRepaid) {
        this.totalRepaid = totalRepaid;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
