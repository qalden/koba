package tz.co.kobatrust.reconciliation.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.ApproveLoanDisbursementWithNegativePoolOverrideRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ApproveOverrideResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;

@Component
public class ApproveLoanDisbursementWithNegativePoolOverrideUseCase {

    private final ApprovedOverrideRepository overrideRepository;

    public ApproveLoanDisbursementWithNegativePoolOverrideUseCase(
        ApprovedOverrideRepository overrideRepository
    ) {
        this.overrideRepository = overrideRepository;
    }

    public Mono<ApproveOverrideResponse> execute(
        ApproveLoanDisbursementWithNegativePoolOverrideRequest request
    ) {
        return Mono.fromCallable(() -> ApprovedOverride.approveForMember(
            request.groupId(),
            request.memberId(),
            request.disbursementAmount(),
            request.expiresAt(),
            request.approvedBy(),
            request.reason()
        ))
        .flatMap(override -> overrideRepository.save(override)
            .then(Mono.just(new ApproveOverrideResponse(
                override.getId(),
                override.getStatus().name(),
                override.getExpiresAt()
            )))
        );
    }
}
