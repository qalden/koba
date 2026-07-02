package tz.co.kobatrust.ledger.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.api.dto.request.GetBalanceRequest;
import tz.co.kobatrust.ledger.api.dto.response.BalanceResponse;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.service.BalanceComputationService;

@Component
public class GetBalanceUseCase {

    private final TransactionRepository transactionRepository;
    private final BalanceComputationService balanceComputationService;

    public GetBalanceUseCase(
        TransactionRepository transactionRepository,
        BalanceComputationService balanceComputationService
    ) {
        this.transactionRepository = transactionRepository;
        this.balanceComputationService = balanceComputationService;
    }

    public Mono<BalanceResponse> execute(GetBalanceRequest request) {
        return transactionRepository.findByGroupId(request.groupId())
            // TODO: P2 optimization — for large ledgers, implement running balance snapshots to avoid loading entire transaction history
            .collectList()  // In-memory load acceptable for MVP, but needs optimization for production scale
            .map(transactions -> {
                var runningBalance = balanceComputationService.computeBalance(transactions, request.asOf());
                return new BalanceResponse(
                    request.groupId(),
                    runningBalance.getBalance().getAmount(),
                    runningBalance.getAsOf()
                );
            });
    }
}
