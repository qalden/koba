package tz.co.kobatrust.ledger.domain.value;

import java.time.LocalDate;
import java.util.Objects;

public final class RunningBalance {

    private final Money balance;
    private final LocalDate asOf;

    public RunningBalance(Money balance, LocalDate asOf) {
        Objects.requireNonNull(balance, "Balance cannot be null");
        Objects.requireNonNull(asOf, "AsOf date cannot be null");
        this.balance = balance;
        this.asOf = asOf;
    }

    public Money getBalance() {
        return balance;
    }

    public LocalDate getAsOf() {
        return asOf;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunningBalance that = (RunningBalance) o;
        return Objects.equals(balance, that.balance) &&
            Objects.equals(asOf, that.asOf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(balance, asOf);
    }

    @Override
    public String toString() {
        return "RunningBalance{" +
            "balance=" + balance +
            ", asOf=" + asOf +
            '}';
    }
}
