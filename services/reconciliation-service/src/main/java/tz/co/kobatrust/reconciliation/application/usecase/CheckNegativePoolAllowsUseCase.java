package tz.co.kobatrust.reconciliation.application.usecase;

import java.util.Optional;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckNegativePoolAllowsRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckNegativePoolAllowsResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;

/**
 * CRITICAL USE CASE: Validate negative pool disbursement and mark override as used.
 *
 * DESIGN PRINCIPLE: This use case coordinates TWO critical operations atomically:
 * 1. Validate disbursement against pool and guardrails (ReconciliationGuardrailService)
 * 2. If override is needed, call override.markUsed() + save() in same transaction
 *
 * FAILURE MODES:
 * - Pool would go negative AND no valid override exists → NegativePoolException
 * - Pool would go negative AND override amount insufficient → NegativePoolException
 * - Override is expired → NegativePoolException (findActiveByGroupIdAndMemberId filters)
 * - Pool remains positive → no override needed, return allowed=true
 *
 * INVARIANT: Overrides can ONLY be marked used in this use case, ensuring:
 * 1. Each override is used exactly once for ONE disbursement transaction
 * 2. Cannot be reused across multiple disbursement attempts
 * 3. Atomicity: override.markUsed() + repository.save() in same Mono
 */
@Component
public class CheckNegativePoolAllowsUseCase {

    private final ReconciliationGuardrailService guardrailService;
    private final ApprovedOverrideRepository overrideRepository;

    public CheckNegativePoolAllowsUseCase(
        ReconciliationGuardrailService guardrailService,
        ApprovedOverrideRepository overrideRepository
    ) {
        this.guardrailService = guardrailService;
        this.overrideRepository = overrideRepository;
    }

    /**
     * Execute: Check if disbursement is allowed and mark override as used if needed.
     *
     * CRITICAL ATOMICITY:
     * - If guardrailService returns an override, IMMEDIATELY call markUsed() and save()
     * - This happens in the same reactive pipeline, ensuring transactional consistency
     * - If save() fails, the entire operation fails; override remains ACTIVE
     *
     * @param request Contains groupId, memberId, proposedDisbursement, currentPoolBalance
     * @return Response with allowed=true (and overrideUsed=true if override was used)
     * @throws NegativePoolException if disbursement would go negative without valid override
     */
    public Mono<CheckNegativePoolAllowsResponse> execute(
        CheckNegativePoolAllowsRequest request
    ) {
        return guardrailService.findActiveOverrideIfNegativePoolAllowed(
            request.groupId(),
            request.memberId(),
            request.proposedDisbursement(),
            request.currentPoolBalance(),
            overrideRepository
        ).flatMap(optionalOverride -> {
            if (optionalOverride.isEmpty()) {
                // Pool remains positive, no override needed
                return Mono.just(new CheckNegativePoolAllowsResponse(true, "Pool remains positive"));
            }

            // Override is needed: mark it as used and save atomically
            ApprovedOverride override = optionalOverride.get();
            override.markUsed();

            return overrideRepository.save(override)
                .then(Mono.just(new CheckNegativePoolAllowsResponse(
                    true,
                    "Disbursement allowed with active override"
                )));
        });
    }
}
