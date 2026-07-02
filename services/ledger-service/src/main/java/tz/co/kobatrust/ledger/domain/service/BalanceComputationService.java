package tz.co.kobatrust.ledger.domain.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.RunningBalance;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;

@Component
public class BalanceComputationService {

    public RunningBalance computeBalance(List<Transaction> transactions, LocalDate asOf) {
        Money balance = Money.of(BigDecimal.ZERO);
        for (Transaction txn : transactions) {
            if (txn.getRecordedDate().isBefore(asOf) || txn.getRecordedDate().isEqual(asOf)) {
                // Include RECORDED and SETTLED transactions in balance; exclude REVERSED
                if (txn.getStatus() != TransactionStatus.REVERSED) {
                    balance = balance.add(txn.getAmount());
                }
            }
        }
        return new RunningBalance(balance, asOf);
    }

    public RunningBalance computeCurrentBalance(List<Transaction> transactions) {
        return computeBalance(transactions, LocalDate.now());
    }

    public RunningBalance computeBalanceByMember(List<Transaction> memberTransactions, UUID memberId, LocalDate asOf) {
        List<Transaction> filtered = memberTransactions.stream()
            .filter(txn -> txn.getMemberId().equals(memberId))
            .toList();
        return computeBalance(filtered, asOf);
    }
}
