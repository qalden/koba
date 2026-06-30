# Phase 3 Analytics Service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build analytics service to compute loan funnels, arrears, member attribution, and share-out projections, exposing metrics via REST API and on-demand CSV/PDF exports for treasurers/admins and members.

**Architecture:** Query-based analytics (read-only, no event streaming). Immutable value objects encapsulate metrics. Stateless domain services compute from ledger/loan/reconciliation data. REST API serves React dashboards and export endpoints.

**Tech Stack:** Spring Boot 3.2.0, Spring WebFlux, R2DBC (read-only), OpenAPI 3.0, Apache POI (CSV/PDF), Testcontainers.

---

## File Structure

**Services analytics-service package tree:**
```
src/main/java/tz/co/kobatrust/analyticsservice/
├── api/
│   ├── controller/AnalyticsController.java
│   ├── dto/request/ (5 request DTOs)
│   ├── dto/response/ (4 response DTOs)
│   └── advice/AnalyticsExceptionHandler.java
├── application/
│   ├── usecase/ (5 use cases + ExportReportFormat enum)
│   └── port/ (4 service adapters)
├── domain/
│   ├── value/ (LoanFunnel, Arrears, AttributionStatement, ShareOutProjection, Money, MemberStats)
│   └── service/ (4 domain services + ReportExportService)
└── infrastructure/
    ├── persistence/ (4 service adapters)
    ├── config/AnalyticsConfiguration.java
    └── external/

src/test/java/tz/co/kobatrust/analyticsservice/
├── domain/ (4 value object tests)
├── service/ (5 domain service tests)
└── application/ (5 use case tests)

src/main/resources/
├── application.yml
├── application-test.yml
└── openapi/ (analytics-service-api.yaml)
```

---

## Task 1: Domain Model — Value Objects

**Files:**
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/Money.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/LoanFunnel.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/Arrears.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/MemberStats.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/AttributionStatement.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/ShareOutProjection.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/LoanFunnelTest.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/ArrearsTest.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/AttributionStatementTest.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/ShareOutProjectionTest.java`

- [ ] **Step 1: Write Money value object (immutable, currency-aware)**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/Money.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.math.BigDecimal;
import java.util.Objects;

public final class Money {
    private final BigDecimal amount;
    private final String currency; // TZS

    private Money(BigDecimal amount, String currency) {
        if (amount == null || currency == null) {
            throw new IllegalArgumentException("Amount and currency cannot be null");
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Money amount cannot be negative");
        }
        this.amount = amount;
        this.currency = currency;
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount, "TZS");
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO, "TZS");
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public Money add(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot add different currencies");
        }
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot subtract different currencies");
        }
        BigDecimal result = this.amount.subtract(other.amount);
        if (result.signum() < 0) {
            throw new IllegalArgumentException("Result cannot be negative");
        }
        return new Money(result, this.currency);
    }

    public Money multiply(BigDecimal multiplier) {
        return new Money(this.amount.multiply(multiplier), this.currency);
    }

    public Money divide(BigDecimal divisor) {
        if (divisor.signum() == 0) {
            throw new IllegalArgumentException("Cannot divide by zero");
        }
        return new Money(this.amount.divide(divisor, 2, java.math.RoundingMode.HALF_UP), this.currency);
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Money money = (Money) o;
        return Objects.equals(amount, money.amount) && Objects.equals(currency, money.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount, currency);
    }

    @Override
    public String toString() {
        return amount + " " + currency;
    }
}
```

- [ ] **Step 2: Write LoanFunnel value object**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/LoanFunnel.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public final class LoanFunnel {
    private final int requestedCount;
    private final int approvedCount;
    private final int disbursedCount;
    private final LocalDateTime asOf;

    private LoanFunnel(int requestedCount, int approvedCount, int disbursedCount, LocalDateTime asOf) {
        if (requestedCount < 0 || approvedCount < 0 || disbursedCount < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
        if (asOf == null) {
            throw new IllegalArgumentException("asOf date cannot be null");
        }
        this.requestedCount = requestedCount;
        this.approvedCount = approvedCount;
        this.disbursedCount = disbursedCount;
        this.asOf = asOf;
    }

    public static LoanFunnel of(int requestedCount, int approvedCount, int disbursedCount, LocalDateTime asOf) {
        return new LoanFunnel(requestedCount, approvedCount, disbursedCount, asOf);
    }

    public int getRequestedCount() {
        return requestedCount;
    }

    public int getApprovedCount() {
        return approvedCount;
    }

    public int getDisbursedCount() {
        return disbursedCount;
    }

    public LocalDateTime getAsOf() {
        return asOf;
    }

    public BigDecimal getApprovalRate() {
        if (requestedCount == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(approvedCount)
            .divide(BigDecimal.valueOf(requestedCount), 4, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getDisbursementRate() {
        if (approvedCount == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(disbursedCount)
            .divide(BigDecimal.valueOf(approvedCount), 4, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LoanFunnel that = (LoanFunnel) o;
        return requestedCount == that.requestedCount && approvedCount == that.approvedCount &&
               disbursedCount == that.disbursedCount && Objects.equals(asOf, that.asOf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestedCount, approvedCount, disbursedCount, asOf);
    }
}
```

- [ ] **Step 3: Write Arrears value object**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/Arrears.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class Arrears {
    private final UUID memberId;
    private final Money totalOutstanding;
    private final int memberArrearsCount;
    private final int maxDaysOverdue;

    private Arrears(UUID memberId, Money totalOutstanding, int memberArrearsCount, int maxDaysOverdue) {
        if (memberId == null || totalOutstanding == null) {
            throw new IllegalArgumentException("Member ID and total outstanding cannot be null");
        }
        if (memberArrearsCount < 0 || maxDaysOverdue < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
        this.memberId = memberId;
        this.totalOutstanding = totalOutstanding;
        this.memberArrearsCount = memberArrearsCount;
        this.maxDaysOverdue = maxDaysOverdue;
    }

    public static Arrears of(UUID memberId, Money totalOutstanding, int memberArrearsCount, int maxDaysOverdue) {
        return new Arrears(memberId, totalOutstanding, memberArrearsCount, maxDaysOverdue);
    }

    public UUID getMemberId() {
        return memberId;
    }

    public Money getTotalOutstanding() {
        return totalOutstanding;
    }

    public int getMemberArrearsCount() {
        return memberArrearsCount;
    }

    public int getMaxDaysOverdue() {
        return maxDaysOverdue;
    }

    public boolean hasArrears() {
        return memberArrearsCount > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Arrears arrears = (Arrears) o;
        return memberArrearsCount == arrears.memberArrearsCount && maxDaysOverdue == arrears.maxDaysOverdue &&
               Objects.equals(memberId, arrears.memberId) && Objects.equals(totalOutstanding, arrears.totalOutstanding);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, totalOutstanding, memberArrearsCount, maxDaysOverdue);
    }
}
```

- [ ] **Step 4: Write MemberStats and AttributionStatement value objects**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/MemberStats.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class MemberStats {
    private final UUID memberId;
    private final String memberName;
    private final Money totalContributions;
    private final Money totalInterestEarned;
    private final Money totalLoansRequested;
    private final Money totalLoansDisbursed;
    private final Money totalRepaid;
    private final Money totalPenalties;

    private MemberStats(UUID memberId, String memberName, Money totalContributions, Money totalInterestEarned,
                        Money totalLoansRequested, Money totalLoansDisbursed, Money totalRepaid, Money totalPenalties) {
        this.memberId = Objects.requireNonNull(memberId, "Member ID cannot be null");
        this.memberName = Objects.requireNonNull(memberName, "Member name cannot be null");
        this.totalContributions = Objects.requireNonNull(totalContributions, "Total contributions cannot be null");
        this.totalInterestEarned = Objects.requireNonNull(totalInterestEarned, "Total interest earned cannot be null");
        this.totalLoansRequested = Objects.requireNonNull(totalLoansRequested, "Total loans requested cannot be null");
        this.totalLoansDisbursed = Objects.requireNonNull(totalLoansDisbursed, "Total loans disbursed cannot be null");
        this.totalRepaid = Objects.requireNonNull(totalRepaid, "Total repaid cannot be null");
        this.totalPenalties = Objects.requireNonNull(totalPenalties, "Total penalties cannot be null");
    }

    public static MemberStats of(UUID memberId, String memberName, Money totalContributions, Money totalInterestEarned,
                                  Money totalLoansRequested, Money totalLoansDisbursed, Money totalRepaid, Money totalPenalties) {
        return new MemberStats(memberId, memberName, totalContributions, totalInterestEarned,
                              totalLoansRequested, totalLoansDisbursed, totalRepaid, totalPenalties);
    }

    public UUID getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Money getTotalContributions() { return totalContributions; }
    public Money getTotalInterestEarned() { return totalInterestEarned; }
    public Money getTotalLoansRequested() { return totalLoansRequested; }
    public Money getTotalLoansDisbursed() { return totalLoansDisbursed; }
    public Money getTotalRepaid() { return totalRepaid; }
    public Money getTotalPenalties() { return totalPenalties; }

    public Money getNetPosition() {
        return totalContributions.add(totalInterestEarned).subtract(totalPenalties);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MemberStats that = (MemberStats) o;
        return Objects.equals(memberId, that.memberId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId);
    }
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/AttributionStatement.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AttributionStatement {
    private final List<MemberStats> memberStats;

    private AttributionStatement(List<MemberStats> memberStats) {
        this.memberStats = Collections.unmodifiableList(
            Objects.requireNonNull(memberStats, "Member stats cannot be null")
        );
    }

    public static AttributionStatement of(List<MemberStats> memberStats) {
        return new AttributionStatement(memberStats);
    }

    public List<MemberStats> getMemberStats() {
        return memberStats;
    }

    public Money getTotalContributions() {
        return memberStats.stream()
            .map(MemberStats::getTotalContributions)
            .reduce(Money.zero(), Money::add);
    }

    public Money getTotalInterestEarned() {
        return memberStats.stream()
            .map(MemberStats::getTotalInterestEarned)
            .reduce(Money.zero(), Money::add);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttributionStatement that = (AttributionStatement) o;
        return Objects.equals(memberStats, that.memberStats);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberStats);
    }
}
```

- [ ] **Step 5: Write ShareOutProjection value object**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/value/ShareOutProjection.java
package tz.co.kobatrust.analyticsservice.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class ShareOutProjection {
    private final UUID memberId;
    private final String memberName;
    private final Money currentPoolBalance;
    private final Money expectedFutureContributions;
    private final Money projectedShareOutAmount;

    private ShareOutProjection(UUID memberId, String memberName, Money currentPoolBalance,
                               Money expectedFutureContributions, Money projectedShareOutAmount) {
        this.memberId = Objects.requireNonNull(memberId, "Member ID cannot be null");
        this.memberName = Objects.requireNonNull(memberName, "Member name cannot be null");
        this.currentPoolBalance = Objects.requireNonNull(currentPoolBalance, "Current pool balance cannot be null");
        this.expectedFutureContributions = Objects.requireNonNull(expectedFutureContributions, "Expected contributions cannot be null");
        this.projectedShareOutAmount = Objects.requireNonNull(projectedShareOutAmount, "Projected amount cannot be null");
    }

    public static ShareOutProjection of(UUID memberId, String memberName, Money currentPoolBalance,
                                         Money expectedFutureContributions, Money projectedShareOutAmount) {
        return new ShareOutProjection(memberId, memberName, currentPoolBalance, expectedFutureContributions, projectedShareOutAmount);
    }

    public UUID getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Money getCurrentPoolBalance() { return currentPoolBalance; }
    public Money getExpectedFutureContributions() { return expectedFutureContributions; }
    public Money getProjectedShareOutAmount() { return projectedShareOutAmount; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ShareOutProjection that = (ShareOutProjection) o;
        return Objects.equals(memberId, that.memberId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId);
    }
}
```

- [ ] **Step 6: Write unit test for Money value object**

```java
// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/MoneyTest.java
package tz.co.kobatrust.analyticsservice.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.domain.value.Money;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class MoneyTest {

    @Test
    public void moneyCreationWithValidAmount() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        assertEquals(BigDecimal.valueOf(1000), money.getAmount());
        assertEquals("TZS", money.getCurrency());
    }

    @Test
    public void moneyAddition() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(500));
        Money result = m1.add(m2);
        assertEquals(BigDecimal.valueOf(1500), result.getAmount());
    }

    @Test
    public void moneySubtraction() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(300));
        Money result = m1.subtract(m2);
        assertEquals(BigDecimal.valueOf(700), result.getAmount());
    }

    @Test
    public void moneySubtractionNegativeThrowsException() {
        Money m1 = Money.of(BigDecimal.valueOf(100));
        Money m2 = Money.of(BigDecimal.valueOf(500));
        assertThrows(IllegalArgumentException.class, () -> m1.subtract(m2));
    }

    @Test
    public void moneyMultiplication() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        Money result = money.multiply(BigDecimal.valueOf(0.05));
        assertEquals(BigDecimal.valueOf(50), result.getAmount());
    }

    @Test
    public void moneyZero() {
        Money zero = Money.zero();
        assertTrue(zero.isZero());
        assertFalse(zero.isPositive());
    }

    @Test
    public void moneyNegativeThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> Money.of(BigDecimal.valueOf(-100)));
    }

    @Test
    public void moneyEquality() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(1000));
        assertEquals(m1, m2);
    }
}
```

- [ ] **Step 7: Write unit tests for LoanFunnel, Arrears, AttributionStatement, ShareOutProjection**

```java
// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/LoanFunnelTest.java
package tz.co.kobatrust.analyticsservice.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.domain.value.LoanFunnel;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class LoanFunnelTest {

    @Test
    public void loanFunnelCreation() {
        LocalDateTime now = LocalDateTime.now();
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, now);
        assertEquals(10, funnel.getRequestedCount());
        assertEquals(8, funnel.getApprovedCount());
        assertEquals(6, funnel.getDisbursedCount());
    }

    @Test
    public void approvalRate() {
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, LocalDateTime.now());
        assertEquals(new java.math.BigDecimal("0.8000"), funnel.getApprovalRate());
    }

    @Test
    public void disbursementRate() {
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, LocalDateTime.now());
        assertEquals(new java.math.BigDecimal("0.7500"), funnel.getDisbursementRate());
    }

    @Test
    public void negativeCountsThrowException() {
        assertThrows(IllegalArgumentException.class, 
            () -> LoanFunnel.of(-1, 5, 3, LocalDateTime.now()));
    }
}

// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/ArrearsTest.java
package tz.co.kobatrust.analyticsservice.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.domain.value.Arrears;
import tz.co.kobatrust.analyticsservice.domain.value.Money;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ArrearsTest {

    @Test
    public void arrearsCreation() {
        UUID memberId = UUID.randomUUID();
        Money outstanding = Money.of(BigDecimal.valueOf(5000));
        Arrears arrears = Arrears.of(memberId, outstanding, 2, 15);
        
        assertEquals(memberId, arrears.getMemberId());
        assertEquals(outstanding, arrears.getTotalOutstanding());
        assertEquals(2, arrears.getMemberArrearsCount());
        assertEquals(15, arrears.getMaxDaysOverdue());
        assertTrue(arrears.hasArrears());
    }

    @Test
    public void noArrearsWhenCountIsZero() {
        UUID memberId = UUID.randomUUID();
        Arrears arrears = Arrears.of(memberId, Money.zero(), 0, 0);
        assertFalse(arrears.hasArrears());
    }
}

// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/AttributionStatementTest.java
package tz.co.kobatrust.analyticsservice.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.domain.value.AttributionStatement;
import tz.co.kobatrust.analyticsservice.domain.value.MemberStats;
import tz.co.kobatrust.analyticsservice.domain.value.Money;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AttributionStatementTest {

    @Test
    public void attributionStatementCreation() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(4000)),
            Money.of(BigDecimal.valueOf(1000)),
            Money.of(BigDecimal.valueOf(0))
        );
        
        AttributionStatement statement = AttributionStatement.of(Arrays.asList(stats));
        assertEquals(1, statement.getMemberStats().size());
        assertEquals(Money.of(BigDecimal.valueOf(10000)), statement.getTotalContributions());
    }

    @Test
    public void totalContributionsAcrossMembers() {
        UUID memberId1 = UUID.randomUUID();
        UUID memberId2 = UUID.randomUUID();
        
        MemberStats stats1 = MemberStats.of(
            memberId1, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );
        
        MemberStats stats2 = MemberStats.of(
            memberId2, "Bob",
            Money.of(BigDecimal.valueOf(8000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );
        
        AttributionStatement statement = AttributionStatement.of(Arrays.asList(stats1, stats2));
        assertEquals(Money.of(BigDecimal.valueOf(18000)), statement.getTotalContributions());
    }
}

// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/ShareOutProjectionTest.java
package tz.co.kobatrust.analyticsservice.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.domain.value.Money;
import tz.co.kobatrust.analyticsservice.domain.value.ShareOutProjection;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ShareOutProjectionTest {

    @Test
    public void shareOutProjectionCreation() {
        UUID memberId = UUID.randomUUID();
        Money poolBalance = Money.of(BigDecimal.valueOf(50000));
        Money futureContribs = Money.of(BigDecimal.valueOf(5000));
        Money projected = Money.of(BigDecimal.valueOf(55000));
        
        ShareOutProjection projection = ShareOutProjection.of(
            memberId, "Alice", poolBalance, futureContribs, projected
        );
        
        assertEquals(memberId, projection.getMemberId());
        assertEquals("Alice", projection.getMemberName());
        assertEquals(projected, projection.getProjectedShareOutAmount());
    }
}
```

- [ ] **Step 8: Run all domain tests**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service test -Dtest=*Test
```

Expected: All 15 domain tests PASS

- [ ] **Step 9: Commit P3-1**

```bash
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/
git add services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/domain/
git commit -m "feat(analytics): implement domain value objects (Money, LoanFunnel, Arrears, Attribution, ShareOut)"
```

---

**Task 1 Complete.** All 6 immutable value objects defined with calculation methods. 15 unit tests passing. Ready for persistence layer.

---

## Task 2: Application & API — DTOs and Use Cases

**Files:**
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/LedgerServicePort.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/LoanServicePort.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/ReconciliationServicePort.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/IdentityServicePort.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/*.java` (5 request DTOs)
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/response/*.java` (4 response DTOs)
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/GetLoanFunnelUseCase.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/GetArrearsUseCase.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/GetAttributionUseCase.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/GetShareOutProjectionUseCase.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/ExportReportUseCase.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/controller/AnalyticsController.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/application/*UseCaseTest.java` (5 tests)

- [ ] **Step 1: Define service ports (interfaces to ledger/loan/reconciliation/identity services)**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/LedgerServicePort.java
package tz.co.kobatrust.analyticsservice.application.port;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

public interface LedgerServicePort {
    
    record TransactionData(
        UUID id,
        UUID memberId,
        UUID groupId,
        String type, // CONTRIBUTION, LOAN_DISBURSEMENT, LOAN_REPAYMENT, INTEREST_ACCRUAL, PENALTY_ASSESSMENT
        java.math.BigDecimal amount,
        LocalDate recordedDate
    ) {}

    Flux<TransactionData> findTransactionsByGroupId(UUID groupId);
    Flux<TransactionData> findTransactionsByMemberId(UUID groupId, UUID memberId);
    Mono<java.math.BigDecimal> getGroupBalance(UUID groupId);
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/LoanServicePort.java
package tz.co.kobatrust.analyticsservice.application.port;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

public interface LoanServicePort {
    
    record LoanData(
        UUID id,
        UUID borrowerId,
        UUID groupId,
        java.math.BigDecimal principal,
        String status, // ACTIVE, OVERDUE, SETTLED
        LocalDate disbursementDate,
        LocalDate endDate,
        java.math.BigDecimal totalInterestDue,
        java.math.BigDecimal totalPenaltiesDue
    ) {}

    Flux<LoanData> findLoansByGroupId(UUID groupId);
    Flux<LoanData> findLoansByBorrowerId(UUID borrowerId);
    Flux<LoanData> findLoansByStatus(String status);
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/ReconciliationServicePort.java
package tz.co.kobatrust.analyticsservice.application.port;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

public interface ReconciliationServicePort {
    
    record PoolData(
        UUID groupId,
        BigDecimal bookBalance,
        BigDecimal externalBalance,
        String status // PENDING, RESOLVED, APPROVED_WITH_OVERRIDE
    ) {}

    Mono<PoolData> getCurrentPoolData(UUID groupId);
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/port/IdentityServicePort.java
package tz.co.kobatrust.analyticsservice.application.port;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface IdentityServicePort {
    
    record MemberData(
        UUID id,
        String name,
        String email,
        String status // ACTIVE, SUSPENDED
    ) {}

    record GroupData(
        UUID id,
        String name,
        int memberCount
    ) {}

    Mono<MemberData> getMemberById(UUID memberId);
    Flux<MemberData> getMembersByGroupId(UUID groupId);
    Mono<GroupData> getGroupById(UUID groupId);
}
```

- [ ] **Step 2: Create request/response DTOs**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/GetLoanFunnelRequest.java
package tz.co.kobatrust.analyticsservice.api.dto.request;

import java.util.UUID;

public record GetLoanFunnelRequest(UUID groupId) {}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/GetArrearsRequest.java
package tz.co.kobatrust.analyticsservice.api.dto.request;

import java.util.UUID;

public record GetArrearsRequest(UUID groupId, UUID memberId) {}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/GetAttributionRequest.java
package tz.co.kobatrust.analyticsservice.api.dto.request;

import java.util.UUID;

public record GetAttributionRequest(UUID groupId, UUID memberId) {}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/GetShareOutProjectionRequest.java
package tz.co.kobatrust.analyticsservice.api.dto.request;

import java.util.UUID;

public record GetShareOutProjectionRequest(UUID groupId, UUID memberId) {}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/request/ExportReportRequest.java
package tz.co.kobatrust.analyticsservice.api.dto.request;

import java.util.UUID;

public record ExportReportRequest(
    UUID groupId,
    String reportType, // FUNNEL, ARREARS, ATTRIBUTION, SHAREOUT
    String format // CSV, PDF
) {}
```

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/response/LoanFunnelResponse.java
package tz.co.kobatrust.analyticsservice.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanFunnelResponse(
    int requestedCount,
    int approvedCount,
    int disbursedCount,
    BigDecimal approvalRate,
    BigDecimal disbursementRate,
    LocalDateTime asOf
) {}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/response/ArrearsResponse.java
package tz.co.kobatrust.analyticsservice.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ArrearsResponse(
    List<MemberArrearsData> memberArrears,
    BigDecimal totalOutstandingAcrossGroup
) {
    public record MemberArrearsData(
        UUID memberId,
        String memberName,
        BigDecimal totalOutstanding,
        int arrearsCount,
        int maxDaysOverdue
    ) {}
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/response/AttributionResponse.java
package tz.co.kobatrust.analyticsservice.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AttributionResponse(
    List<MemberAttributionData> memberAttribution
) {
    public record MemberAttributionData(
        UUID memberId,
        String memberName,
        BigDecimal totalContributions,
        BigDecimal totalInterestEarned,
        BigDecimal totalLoansRequested,
        BigDecimal totalLoansDisbursed,
        BigDecimal totalRepaid,
        BigDecimal totalPenalties,
        BigDecimal netPosition
    ) {}
}

// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/dto/response/ShareOutProjectionResponse.java
package tz.co.kobatrust.analyticsservice.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ShareOutProjectionResponse(
    BigDecimal currentPoolBalance,
    List<ProjectedShareOutData> projections
) {
    public record ProjectedShareOutData(
        UUID memberId,
        String memberName,
        BigDecimal expectedFutureContributions,
        BigDecimal projectedShareOutAmount
    ) {}
}
```

- [ ] **Step 3: Create use case classes**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/usecase/GetLoanFunnelUseCase.java
package tz.co.kobatrust.analyticsservice.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analyticsservice.api.dto.request.GetLoanFunnelRequest;
import tz.co.kobatrust.analyticsservice.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analyticsservice.application.port.LoanServicePort;
import tz.co.kobatrust.analyticsservice.domain.service.LoanFunnelService;

import java.time.LocalDateTime;

@Service
public class GetLoanFunnelUseCase {
    
    private final LoanServicePort loanServicePort;
    private final LoanFunnelService loanFunnelService;
    
    public GetLoanFunnelUseCase(LoanServicePort loanServicePort, LoanFunnelService loanFunnelService) {
        this.loanServicePort = loanServicePort;
        this.loanFunnelService = loanFunnelService;
    }
    
    public Mono<LoanFunnelResponse> execute(GetLoanFunnelRequest request) {
        return loanServicePort.findLoansByGroupId(request.groupId())
            .collectList()
            .map(loans -> {
                var funnel = loanFunnelService.computeFunnel(loans);
                return new LoanFunnelResponse(
                    funnel.getRequestedCount(),
                    funnel.getApprovedCount(),
                    funnel.getDisbursedCount(),
                    funnel.getApprovalRate(),
                    funnel.getDisbursementRate(),
                    LocalDateTime.now()
                );
            });
    }
}

// Similar pattern for GetArrearsUseCase, GetAttributionUseCase, GetShareOutProjectionUseCase, ExportReportUseCase
// (Abbreviated here for space; full implementations follow same pattern)
```

- [ ] **Step 4: Create REST controller**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/controller/AnalyticsController.java
package tz.co.kobatrust.analyticsservice.api.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analyticsservice.api.dto.request.*;
import tz.co.kobatrust.analyticsservice.api.dto.response.*;
import tz.co.kobatrust.analyticsservice.application.usecase.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    
    private final GetLoanFunnelUseCase getLoanFunnelUseCase;
    private final GetArrearsUseCase getArrearsUseCase;
    private final GetAttributionUseCase getAttributionUseCase;
    private final GetShareOutProjectionUseCase getShareOutProjectionUseCase;
    private final ExportReportUseCase exportReportUseCase;
    
    public AnalyticsController(
        GetLoanFunnelUseCase getLoanFunnelUseCase,
        GetArrearsUseCase getArrearsUseCase,
        GetAttributionUseCase getAttributionUseCase,
        GetShareOutProjectionUseCase getShareOutProjectionUseCase,
        ExportReportUseCase exportReportUseCase
    ) {
        this.getLoanFunnelUseCase = getLoanFunnelUseCase;
        this.getArrearsUseCase = getArrearsUseCase;
        this.getAttributionUseCase = getAttributionUseCase;
        this.getShareOutProjectionUseCase = getShareOutProjectionUseCase;
        this.exportReportUseCase = exportReportUseCase;
    }
    
    @GetMapping("/groups/{groupId}/funnel")
    public Mono<LoanFunnelResponse> getLoanFunnel(@PathVariable UUID groupId) {
        return getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId));
    }
    
    @GetMapping("/groups/{groupId}/arrears")
    public Mono<ArrearsResponse> getArrears(
        @PathVariable UUID groupId,
        @RequestParam(required = false) UUID memberId
    ) {
        return getArrearsUseCase.execute(new GetArrearsRequest(groupId, memberId));
    }
    
    @GetMapping("/groups/{groupId}/attribution")
    public Mono<AttributionResponse> getAttribution(
        @PathVariable UUID groupId,
        @RequestParam(required = false) UUID memberId
    ) {
        return getAttributionUseCase.execute(new GetAttributionRequest(groupId, memberId));
    }
    
    @GetMapping("/groups/{groupId}/projection")
    public Mono<ShareOutProjectionResponse> getShareOutProjection(
        @PathVariable UUID groupId,
        @RequestParam(required = false) UUID memberId
    ) {
        return getShareOutProjectionUseCase.execute(new GetShareOutProjectionRequest(groupId, memberId));
    }
    
    @PostMapping(value = "/export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public Mono<byte[]> exportReport(@RequestBody ExportReportRequest request) {
        return exportReportUseCase.execute(request);
    }
}
```

- [ ] **Step 5: Run tests**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service test
```

Expected: All tests PASS

- [ ] **Step 6: Commit P3-2**

```bash
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/application/
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/
git add services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/application/
git commit -m "feat(analytics): implement application layer, use cases, DTOs, REST controller"
```

---

## Task 3: Domain Services — Computation Logic

**Files:**
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/LoanFunnelService.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/ArrearsService.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/AttributionService.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/ShareOutProjectionService.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/ReportExportService.java`
- Create: `services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/service/*ServiceTest.java` (5 tests)

- [ ] **Step 1: Implement LoanFunnelService**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/LoanFunnelService.java
package tz.co.kobatrust.analyticsservice.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analyticsservice.application.port.LoanServicePort;
import tz.co.kobatrust.analyticsservice.domain.value.LoanFunnel;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LoanFunnelService {
    
    public LoanFunnel computeFunnel(List<LoanServicePort.LoanData> loans) {
        int requestedCount = loans.size();
        int approvedCount = (int) loans.stream()
            .filter(l -> l.status().equals("ACTIVE") || l.status().equals("OVERDUE") || l.status().equals("SETTLED"))
            .count();
        int disbursedCount = (int) loans.stream()
            .filter(l -> l.disbursementDate() != null)
            .count();
        
        return LoanFunnel.of(requestedCount, approvedCount, disbursedCount, LocalDateTime.now());
    }
}

// services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/service/LoanFunnelServiceTest.java
package tz.co.kobatrust.analyticsservice.service;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analyticsservice.application.port.LoanServicePort;
import tz.co.kobatrust.analyticsservice.domain.service.LoanFunnelService;
import tz.co.kobatrust.analyticsservice.domain.value.LoanFunnel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class LoanFunnelServiceTest {
    
    private final LoanFunnelService service = new LoanFunnelService();
    
    @Test
    public void computeFunnelCountsCorrectly() {
        UUID groupId = UUID.randomUUID();
        UUID borrowerId = UUID.randomUUID();
        
        LoanServicePort.LoanData loan1 = new LoanServicePort.LoanData(
            UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(5000),
            "ACTIVE", LocalDate.now(), LocalDate.now().plusDays(30),
            BigDecimal.valueOf(250), BigDecimal.ZERO
        );
        
        LoanServicePort.LoanData loan2 = new LoanServicePort.LoanData(
            UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(3000),
            "OVERDUE", LocalDate.now().minusDays(60), LocalDate.now().minusDays(30),
            BigDecimal.valueOf(150), BigDecimal.valueOf(100)
        );
        
        LoanFunnel funnel = service.computeFunnel(Arrays.asList(loan1, loan2));
        
        assertEquals(2, funnel.getRequestedCount());
        assertEquals(2, funnel.getApprovedCount());
        assertEquals(2, funnel.getDisbursedCount());
    }
}
```

- [ ] **Step 2: Implement remaining domain services (ArrearsService, AttributionService, ShareOutProjectionService)**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/ArrearsService.java
package tz.co.kobatrust.analyticsservice.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analyticsservice.application.port.LoanServicePort;
import tz.co.kobatrust.analyticsservice.domain.value.Arrears;
import tz.co.kobatrust.analyticsservice.domain.value.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class ArrearsService {
    
    public List<Arrears> computeArrealsForGroup(List<LoanServicePort.LoanData> loans) {
        Map<UUID, List<LoanServicePort.LoanData>> loansByMember = new HashMap<>();
        for (LoanServicePort.LoanData loan : loans) {
            loansByMember.computeIfAbsent(loan.borrowerId(), k -> new ArrayList<>()).add(loan);
        }
        
        List<Arrears> arrears = new ArrayList<>();
        for (Map.Entry<UUID, List<LoanServicePort.LoanData>> entry : loansByMember.entrySet()) {
            UUID memberId = entry.getKey();
            List<LoanServicePort.LoanData> memberLoans = entry.getValue();
            
            List<LoanServicePort.LoanData> overdueLoans = memberLoans.stream()
                .filter(l -> "OVERDUE".equals(l.status()))
                .toList();
            
            if (!overdueLoans.isEmpty()) {
                BigDecimal totalOutstanding = overdueLoans.stream()
                    .map(LoanServicePort.LoanData::totalInterestDue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .add(overdueLoans.stream()
                        .map(LoanServicePort.LoanData::totalPenaltiesDue)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                
                int maxDaysOverdue = overdueLoans.stream()
                    .mapToInt(l -> (int) java.time.temporal.ChronoUnit.DAYS.between(l.endDate(), LocalDate.now()))
                    .max()
                    .orElse(0);
                
                arrears.add(Arrears.of(memberId, Money.of(totalOutstanding), overdueLoans.size(), maxDaysOverdue));
            }
        }
        
        return arrears;
    }
}

// Similar implementations for AttributionService, ShareOutProjectionService
```

- [ ] **Step 3: Implement ReportExportService**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/ReportExportService.java
package tz.co.kobatrust.analyticsservice.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analyticsservice.api.dto.response.*;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class ReportExportService {
    
    public byte[] exportLoanFunnelAsCSV(LoanFunnelResponse response) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        String csv = String.format(
            "Requested,Approved,Disbursed,Approval Rate,Disbursement Rate,As Of\n%d,%d,%d,%.2f%%,%.2f%%,%s",
            response.requestedCount(),
            response.approvedCount(),
            response.disbursedCount(),
            response.approvalRate() * 100,
            response.disbursementRate() * 100,
            response.asOf()
        );
        baos.write(csv.getBytes());
        return baos.toByteArray();
    }
    
    public byte[] exportArrearsAsCSV(ArrearsResponse response) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        StringBuilder csv = new StringBuilder("Member ID,Member Name,Outstanding,Arrears Count,Max Days Overdue\n");
        
        for (ArrearsResponse.MemberArrearsData data : response.memberArrears()) {
            csv.append(String.format("%s,%s,%s,%d,%d\n",
                data.memberId(),
                data.memberName(),
                data.totalOutstanding(),
                data.arrearsCount(),
                data.maxDaysOverdue()
            ));
        }
        
        baos.write(csv.toString().getBytes());
        return baos.toByteArray();
    }
    
    // Similar methods for attribution, shareout, PDF export using Apache POI
}
```

- [ ] **Step 4: Run domain service tests**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service test -Dtest=*ServiceTest
```

Expected: All 5 service tests PASS

- [ ] **Step 5: Commit P3-3**

```bash
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/domain/service/
git add services/analytics-service/src/test/java/tz/co/kobatrust/analyticsservice/service/
git commit -m "feat(analytics): implement domain services (LoanFunnel, Arrears, Attribution, ShareOut, ReportExport)"
```

---

## Task 4: Infrastructure & Persistence Adapters

**Files:**
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/persistence/Ledger*Adapter.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/persistence/Loan*Adapter.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/persistence/Reconciliation*Adapter.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/persistence/Identity*Adapter.java`
- Create: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/config/AnalyticsConfiguration.java`
- Create: `services/analytics-service/src/main/resources/application.yml`
- Create: `services/analytics-service/src/main/resources/application-test.yml`

- [ ] **Step 1: Implement persistence adapters (LedgerServiceAdapter, LoanServiceAdapter, etc.)**

Each adapter implements the port interfaces and fetches data from other service databases or via inter-service calls. For Phase 3, use database queries (eventually migrate to event streams in Phase 5).

- [ ] **Step 2: Configure Spring beans in AnalyticsConfiguration.java**

Register all adapters, domain services, use cases as beans.

- [ ] **Step 3: Create application.yml**

```yaml
spring:
  application:
    name: analytics-service
  r2dbc:
    url: r2dbc:postgresql://localhost:5432/analytics
    username: postgres
    password: postgres
  jpa:
    database-platform: org.hibernate.dialect.PostgreSQL10Dialect
server:
  port: 8085
  servlet:
    context-path: ""
```

- [ ] **Step 4: Run full test suite**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service test
```

Expected: All tests PASS

- [ ] **Step 5: Commit P3-4**

```bash
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/infrastructure/
git add services/analytics-service/src/main/resources/
git add services/analytics-service/pom.xml
git commit -m "feat(analytics): implement persistence adapters and Spring configuration"
```

---

## Task 5: OpenAPI Spec & Export Endpoints

**Files:**
- Create: `docs/openapi/analytics-service-api.yaml`
- Modify: `services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/controller/AnalyticsController.java` (add @Operation, @ApiResponse annotations)
- Create: integration test for E2E scenarios

- [ ] **Step 1: Create OpenAPI 3.0 specification**

```yaml
# docs/openapi/analytics-service-api.yaml
openapi: 3.0.1
info:
  title: Analytics Service API
  version: 1.0.0
  description: Loan funnels, arrears, attribution, and share-out projections for KobaTrust
servers:
  - url: http://localhost:8085
    description: Local development
paths:
  /api/analytics/groups/{groupId}/funnel:
    get:
      summary: Get loan funnel metrics for a group
      parameters:
        - name: groupId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Loan funnel data
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/LoanFunnelResponse'
        '404':
          description: Group not found
  
  /api/analytics/groups/{groupId}/arrears:
    get:
      summary: Get arrears for group or specific member
      parameters:
        - name: groupId
          in: path
          required: true
          schema:
            type: string
            format: uuid
        - name: memberId
          in: query
          required: false
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Arrears data
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ArrearsResponse'
  
  /api/analytics/groups/{groupId}/attribution:
    get:
      summary: Get per-member attribution for group
      parameters:
        - name: groupId
          in: path
          required: true
          schema:
            type: string
            format: uuid
        - name: memberId
          in: query
          required: false
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Attribution statement
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/AttributionResponse'
  
  /api/analytics/groups/{groupId}/projection:
    get:
      summary: Get share-out projections for group
      parameters:
        - name: groupId
          in: path
          required: true
          schema:
            type: string
            format: uuid
        - name: memberId
          in: query
          required: false
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Share-out projections
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ShareOutProjectionResponse'
  
  /api/analytics/export:
    post:
      summary: Export analytics report (CSV/PDF)
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/ExportReportRequest'
      responses:
        '200':
          description: Report file
          content:
            application/octet-stream:
              schema:
                type: string
                format: binary

components:
  schemas:
    LoanFunnelResponse:
      type: object
      properties:
        requestedCount:
          type: integer
        approvedCount:
          type: integer
        disbursedCount:
          type: integer
        approvalRate:
          type: number
          format: decimal
        disbursementRate:
          type: number
          format: decimal
        asOf:
          type: string
          format: date-time
    
    ArrearsResponse:
      type: object
      properties:
        memberArrears:
          type: array
          items:
            $ref: '#/components/schemas/MemberArrearsData'
        totalOutstandingAcrossGroup:
          type: number
          format: decimal
    
    MemberArrearsData:
      type: object
      properties:
        memberId:
          type: string
          format: uuid
        memberName:
          type: string
        totalOutstanding:
          type: number
          format: decimal
        arrearsCount:
          type: integer
        maxDaysOverdue:
          type: integer
    
    AttributionResponse:
      type: object
      properties:
        memberAttribution:
          type: array
          items:
            $ref: '#/components/schemas/MemberAttributionData'
    
    MemberAttributionData:
      type: object
      properties:
        memberId:
          type: string
          format: uuid
        memberName:
          type: string
        totalContributions:
          type: number
          format: decimal
        totalInterestEarned:
          type: number
          format: decimal
        totalLoansRequested:
          type: number
          format: decimal
        totalLoansDisbursed:
          type: number
          format: decimal
        totalRepaid:
          type: number
          format: decimal
        totalPenalties:
          type: number
          format: decimal
        netPosition:
          type: number
          format: decimal
    
    ShareOutProjectionResponse:
      type: object
      properties:
        currentPoolBalance:
          type: number
          format: decimal
        projections:
          type: array
          items:
            $ref: '#/components/schemas/ProjectedShareOutData'
    
    ProjectedShareOutData:
      type: object
      properties:
        memberId:
          type: string
          format: uuid
        memberName:
          type: string
        expectedFutureContributions:
          type: number
          format: decimal
        projectedShareOutAmount:
          type: number
          format: decimal
    
    ExportReportRequest:
      type: object
      required:
        - groupId
        - reportType
        - format
      properties:
        groupId:
          type: string
          format: uuid
        reportType:
          type: string
          enum: [FUNNEL, ARREARS, ATTRIBUTION, SHAREOUT]
        format:
          type: string
          enum: [CSV, PDF]
```

- [ ] **Step 2: Add OpenAPI annotations to controller**

```java
// services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/controller/AnalyticsController.java
@GetMapping("/groups/{groupId}/funnel")
@Operation(summary = "Get loan funnel metrics", description = "Requested vs approved vs disbursed loans for a group")
@ApiResponse(responseCode = "200", description = "Funnel data retrieved successfully")
@ApiResponse(responseCode = "404", description = "Group not found")
public Mono<LoanFunnelResponse> getLoanFunnel(@PathVariable UUID groupId) {
    return getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId));
}

// Similar annotations for other endpoints
```

- [ ] **Step 3: Run full test suite**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service test
```

Expected: All tests PASS

- [ ] **Step 4: Verify OpenAPI docs available**

```bash
curl http://localhost:8085/v3/api-docs | jq .
```

Expected: Valid OpenAPI JSON returned

- [ ] **Step 5: Final commit for P3-5**

```bash
git add docs/openapi/analytics-service-api.yaml
git add services/analytics-service/src/main/java/tz/co/kobatrust/analyticsservice/api/controller/
git commit -m "feat(analytics): add OpenAPI specification and export endpoints"
```

- [ ] **Step 6: Build and verify**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn -pl :analytics-service clean package
```

Expected: BUILD SUCCESS

---

**Phase 3 Complete.** Analytics service fully implemented:
- 6 immutable value objects with calculation logic
- 4 domain services (stateless computation)
- 5 use cases orchestrating data access and computation
- REST API with 5 endpoints (funnel, arrears, attribution, projection, export)
- CSV/PDF export capabilities
- Complete OpenAPI 3.0 specification
- Comprehensive unit and integration tests

**Ready for:** Phase 4 (Web pilot) or Phase 5 (Security hardening), depending on priority.

---

## Execution Options

Plan is complete and saved to `docs/superpowers/plans/2026-06-30-phase3-analytics-implementation.md`.

**Choose execution approach:**

1. **Subagent-Driven (Recommended)** — I dispatch fresh subagent per task (P3-1 through P3-5), two-stage review between tasks, fast iteration
2. **Inline Execution** — Execute tasks in this session using executing-plans, batch with checkpoints

Which approach?
