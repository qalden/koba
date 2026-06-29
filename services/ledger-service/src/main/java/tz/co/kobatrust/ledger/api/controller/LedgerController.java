package tz.co.kobatrust.ledger.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.api.dto.request.GetBalanceRequest;
import tz.co.kobatrust.ledger.api.dto.request.ListTransactionsRequest;
import tz.co.kobatrust.ledger.api.dto.request.RecordTransactionRequest;
import tz.co.kobatrust.ledger.api.dto.response.BalanceResponse;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.application.usecase.GetBalanceUseCase;
import tz.co.kobatrust.ledger.application.usecase.ListTransactionsUseCase;
import tz.co.kobatrust.ledger.application.usecase.RecordTransactionUseCase;

@RestController
@RequestMapping("/api/ledger")
@Tag(name = "Ledger", description = "Transaction ledger and balance endpoints")
public class LedgerController {

    private final RecordTransactionUseCase recordTransactionUseCase;
    private final GetBalanceUseCase getBalanceUseCase;
    private final ListTransactionsUseCase listTransactionsUseCase;

    public LedgerController(
        RecordTransactionUseCase recordTransactionUseCase,
        GetBalanceUseCase getBalanceUseCase,
        ListTransactionsUseCase listTransactionsUseCase
    ) {
        this.recordTransactionUseCase = recordTransactionUseCase;
        this.getBalanceUseCase = getBalanceUseCase;
        this.listTransactionsUseCase = listTransactionsUseCase;
    }

    @PostMapping("/transactions")
    @Operation(summary = "Record a transaction", description = "Record a new financial transaction in the ledger")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Transaction recorded successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public Mono<ResponseEntity<TransactionResponse>> recordTransaction(
        @RequestBody RecordTransactionRequest request
    ) {
        return recordTransactionUseCase.execute(request)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @GetMapping("/groups/{groupId}/transactions")
    @Operation(summary = "List group transactions", description = "Get all transactions for a group")
    @ApiResponse(responseCode = "200", description = "Transactions retrieved successfully")
    public Flux<TransactionResponse> listTransactions(@PathVariable UUID groupId) {
        return listTransactionsUseCase.execute(new ListTransactionsRequest(groupId));
    }

    @GetMapping("/groups/{groupId}/balance")
    @Operation(summary = "Get group balance", description = "Calculate current or historical group balance")
    @ApiResponse(responseCode = "200", description = "Balance calculated successfully")
    public Mono<ResponseEntity<BalanceResponse>> getBalance(
        @PathVariable UUID groupId,
        @RequestParam(required = false) LocalDate asOf
    ) {
        LocalDate date = asOf != null ? asOf : LocalDate.now();
        return getBalanceUseCase.execute(new GetBalanceRequest(groupId, date))
            .map(ResponseEntity::ok);
    }
}
