package tz.co.kobatrust.reconciliation.domain.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.Money;

/**
 * Stateless domain service for reconciliation guardrail validation.
 *
 * DESIGN PRINCIPLE: This service validates constraints WITHOUT side effects.
 * Mutation (markUsed()) and persistence happen in the APPLICATION LAYER (use cases).
 * This separation ensures:
 * 1. Domain logic is testable without I/O
 * 2. Transactions are atomic at the use case level
 * 3. Overrides cannot be reused across multiple disbursements
 */
@Service
public class ReconciliationGuardrailService {

    /**
     * Checks if unresolved variance blocks the proposed operation.
     *
     * INVARIANT: Any operation on a group with PENDING variance must be blocked
     * until variance is resolved or explicitly approved with override.
     *
     * @return empty Mono if no unresolved variance; error Mono if variance blocks
     */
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

    /**
     * Validates if proposed disbursement can proceed given current pool balance.
     *
     * INVARIANT: If disbursement would result in negative pool, an active override must exist
     * and must cover the full disbursement amount.
     *
     * CRITICAL: This method returns the override (if valid and needed) but does NOT mutate it.
     * The APPLICATION LAYER is responsible for:
     * 1. Calling override.markUsed()
     * 2. Calling overrideRepository.save(override)
     * 3. Ensuring this happens atomically with the disbursement transaction
     *
     * @return Optional containing the override IF disbursement would go negative and override is valid;
     *         empty if disbursement is safe (pool remains positive)
     * @throws NegativePoolException if disbursement would go negative AND no valid override exists
     *         OR override amount is insufficient
     */
    public Mono<Optional<ApprovedOverride>> findActiveOverrideIfNegativePoolAllowed(
        UUID groupId,
        UUID memberId,
        BigDecimal proposedDisbursement,
        BigDecimal currentPoolBalance,
        ApprovedOverrideRepository overrideRepository
    ) {
        Money pool = Money.of(currentPoolBalance);
        Money proposed = Money.of(proposedDisbursement);

        Money resultingBalance = pool.subtract(proposed);

        // If pool remains positive, no override needed
        if (!resultingBalance.isNegative()) {
            return Mono.just(Optional.empty());
        }

        // Pool would go negative—validate and return an active override
        return overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId)
            .next()
            .map(override -> {
                // Validate override covers the disbursement
                if (override.getDisbursementAmount().compareTo(proposedDisbursement) < 0) {
                    throw new NegativePoolException(
                        "Proposed disbursement of " + proposedDisbursement +
                        " exceeds override limit of " + override.getDisbursementAmount()
                    );
                }
                return Optional.of(override);
            })
            .switchIfEmpty(Mono.error(new NegativePoolException(
                "Proposed disbursement would result in negative pool balance. No valid override found."
            )));
    }
}
