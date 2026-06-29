package tz.co.kobatrust.reconciliation.domain.service;

import java.math.BigDecimal;
import java.util.UUID;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.Money;

public class ReconciliationGuardrailService {

    public Mono<Void> checkVarianceBlocks(UUID groupId, ReconciliationCycleRepository cycleRepository) {
        return cycleRepository.findLatestByGroupId(groupId)
            .flatMap(optionalCycle -> {
                if (optionalCycle.isEmpty()) {
                    return Mono.empty();
                }
                var cycle = optionalCycle.get();
                if (cycle.isVarianceUnresolved()) {
                    return Mono.error(new VarianceUnresolvedException(
                        "Unresolved variance of " + cycle.getVariance() + " blocks this operation"
                    ));
                }
                return Mono.empty();
            })
            .then();
    }

    public Mono<Void> checkNegativePoolAllows(
        UUID groupId,
        UUID memberId,
        BigDecimal proposedDisbursement,
        BigDecimal currentPoolBalance,
        ApprovedOverrideRepository overrideRepository
    ) {
        Money pool = Money.of(currentPoolBalance);
        Money proposed = Money.of(proposedDisbursement);

        Money resultingBalance = pool.subtract(proposed);

        if (resultingBalance.isNegative()) {
            // Try to find an active override
            return overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId)
                .next()
                .doOnNext(override -> {
                    if (override.getDisbursementAmount().compareTo(proposedDisbursement) < 0) {
                        throw new NegativePoolException(
                            "Proposed disbursement of " + proposedDisbursement +
                            " exceeds override limit of " + override.getDisbursementAmount()
                        );
                    }
                    // Override covers the disbursement, mark it as used
                    override.markUsed();
                })
                .switchIfEmpty(Mono.error(new NegativePoolException(
                    "Proposed disbursement would result in negative pool balance. No valid override found."
                )))
                .then();
        }

        return Mono.empty();
    }

    public static class VarianceUnresolvedException extends RuntimeException {
        public VarianceUnresolvedException(String message) {
            super(message);
        }
    }

    public static class NegativePoolException extends RuntimeException {
        public NegativePoolException(String message) {
            super(message);
        }
    }
}
