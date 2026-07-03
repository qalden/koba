package tz.co.kobatrust.reconciliation.application.usecase;

import java.util.Optional;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckNegativePoolAllowsRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckNegativePoolAllowsResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;

@Component
public class CheckNegativePoolAllowsUseCaseWithOverride {

    private final ReconciliationGuardrailService guardrailService;
    private final ApprovedOverrideRepository overrideRepository;

    public CheckNegativePoolAllowsUseCaseWithOverride(
        ReconciliationGuardrailService guardrailService,
        ApprovedOverrideRepository overrideRepository
    ) {
        this.guardrailService = guardrailService;
        this.overrideRepository = overrideRepository;
    }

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
                return Mono.just(new CheckNegativePoolAllowsResponse(true, false, null));
            }

            ApprovedOverride override = optionalOverride.get();
            override.markUsed();

            return overrideRepository.save(override)
                .then(Mono.just(new CheckNegativePoolAllowsResponse(
                    true,
                    true,
                    override.getId()
                )));
        });
    }
}
