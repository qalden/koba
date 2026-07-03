package tz.co.kobatrust.reconciliation.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.ApproveLoanDisbursementWithNegativePoolOverrideRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ApproveOverrideResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;

/**
 * Use case: Create an ApprovedOverride allowing negative pool disbursement.
 *
 * FLOW:
 * 1. Call ApprovedOverride.approveForMember() to create aggregate with ACTIVE status
 * 2. Save override to repository (publishes NegativePoolOverrideApproved event)
 * 3. Return response with override ID, status, and expiry
 *
 * CRITICAL: This creates the override but does NOT mark it as used.
 * Marking as used happens atomically in CheckNegativePoolAllowsUseCase
 * when the disbursement actually occurs.
 */
@Component
public class ApproveOverrideUseCase {

    private final ApprovedOverrideRepository overrideRepository;

    public ApproveOverrideUseCase(
        ApprovedOverrideRepository overrideRepository
    ) {
        this.overrideRepository = overrideRepository;
    }

    public Mono<ApproveOverrideResponse> execute(
        ApproveLoanDisbursementWithNegativePoolOverrideRequest request
    ) {
        ApprovedOverride override = ApprovedOverride.approveForMember(
            request.groupId(),
            request.memberId(),
            request.disbursementAmount(),
            request.expiresAt(),
            request.approvedBy(),
            request.reason()
        );

        return overrideRepository.save(override)
            .then(Mono.fromCallable(() -> new ApproveOverrideResponse(
                override.getId(),
                override.getGroupId(),
                override.getMemberId(),
                override.getDisbursementAmount(),
                override.getApprovedAt(),
                override.getExpiresAt()
            )));
    }
}
