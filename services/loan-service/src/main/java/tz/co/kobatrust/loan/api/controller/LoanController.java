package tz.co.kobatrust.loan.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.AccrueInterestRequest;
import tz.co.kobatrust.loan.api.dto.request.CreateLoanRequest;
import tz.co.kobatrust.loan.api.dto.request.GetLoanRequest;
import tz.co.kobatrust.loan.api.dto.request.ListLoansRequest;
import tz.co.kobatrust.loan.api.dto.request.MarkOverdueRequest;
import tz.co.kobatrust.loan.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.api.dto.response.RepaymentResponse;
import tz.co.kobatrust.loan.application.usecase.AccrueInterestUseCase;
import tz.co.kobatrust.loan.application.usecase.CreateLoanUseCase;
import tz.co.kobatrust.loan.application.usecase.GetLoanUseCase;
import tz.co.kobatrust.loan.application.usecase.ListLoansUseCase;
import tz.co.kobatrust.loan.application.usecase.MarkOverdueUseCase;
import tz.co.kobatrust.loan.application.usecase.RecordRepaymentUseCase;

@RestController
@RequestMapping("/api/loans")
@Tag(name = "Loans", description = "Loan management endpoints")
public final class LoanController {

    /** Use case for creating loans. */
    private final CreateLoanUseCase createLoanUseCase;

    /** Use case for getting loans. */
    private final GetLoanUseCase getLoanUseCase;

    /** Use case for listing loans. */
    private final ListLoansUseCase listLoansUseCase;

    /** Use case for accruing interest. */
    private final AccrueInterestUseCase accrueInterestUseCase;

    /** Use case for marking loans overdue. */
    private final MarkOverdueUseCase markOverdueUseCase;

    /** Use case for recording repayments. */
    private final RecordRepaymentUseCase recordRepaymentUseCase;

    /**
     * Constructs a new LoanController with the required use cases.
     *
     * @param createLoanUseCase the create loan use case
     * @param getLoanUseCase the get loan use case
     * @param listLoansUseCase the list loans use case
     * @param accrueInterestUseCase the accrue interest use case
     * @param markOverdueUseCase the mark overdue use case
     * @param recordRepaymentUseCase the record repayment use case
     */
    // CHECKSTYLE.OFF: HiddenField
    public LoanController(
            final CreateLoanUseCase createLoanUseCase,
            final GetLoanUseCase getLoanUseCase,
            final ListLoansUseCase listLoansUseCase,
            final AccrueInterestUseCase accrueInterestUseCase,
            final MarkOverdueUseCase markOverdueUseCase,
            final RecordRepaymentUseCase recordRepaymentUseCase
    ) {
        this.createLoanUseCase = createLoanUseCase;
        this.getLoanUseCase = getLoanUseCase;
        this.listLoansUseCase = listLoansUseCase;
        this.accrueInterestUseCase = accrueInterestUseCase;
        this.markOverdueUseCase = markOverdueUseCase;
        this.recordRepaymentUseCase = recordRepaymentUseCase;
    }
    // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Creates a new loan in a group.
     *
     * @param request the create loan request
     * @return a Mono with the created loan response
     */
    @PostMapping
    @Operation(summary = "Create a new loan",
        description = "Create a new loan in a group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201",
            description = "Loan created successfully"),
        @ApiResponse(responseCode = "400",
            description = "Invalid request data")
    })
    public Mono<ResponseEntity<LoanResponse>> createLoan(
            @RequestBody final CreateLoanRequest request) {
        return createLoanUseCase.execute(request)
            .map(response -> ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response));
    }

    /**
     * Retrieves a loan's details by ID.
     *
     * @param id the loan ID
     * @return a Mono with the loan response
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get loan by ID",
        description = "Retrieve a loan's details by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Loan found"),
        @ApiResponse(responseCode = "404",
            description = "Loan not found")
    })
    public Mono<ResponseEntity<LoanResponse>> getLoan(
            @PathVariable final UUID id) {
        return getLoanUseCase.execute(new GetLoanRequest(id))
            .map(ResponseEntity::ok);
    }

    /**
     * Gets all loans for a group.
     *
     * @param groupId the group ID
     * @param status optional loan status filter
     * @param borrowerId optional borrower ID filter
     * @return a Flux with the list of loan responses
     */
    @GetMapping("/groups/{groupId}/loans")
    @Operation(summary = "List group loans",
        description = "Get all loans for a group")
    @ApiResponse(responseCode = "200",
        description = "Loans list retrieved")
    public Flux<LoanResponse> listLoans(
            @PathVariable final UUID groupId,
            @RequestParam(required = false) final String status,
            @RequestParam(required = false) final UUID borrowerId) {
        return listLoansUseCase.execute(
            new ListLoansRequest(groupId, status, borrowerId));
    }

    /**
     * Adds accrued interest for a cycle.
     *
     * @param id the loan ID
     * @param cycle the interest cycle
     * @return a Mono with the updated loan response
     */
    @PostMapping("/{id}/accrue-interest")
    @Operation(summary = "Accrue interest",
        description = "Add accrued interest for a cycle")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200",
            description = "Interest accrued successfully"),
        @ApiResponse(responseCode = "404",
            description = "Loan not found")
    })
    public Mono<ResponseEntity<LoanResponse>> accrueInterest(
            @PathVariable final UUID id,
            @RequestParam final int cycle) {
        return accrueInterestUseCase
            .execute(new AccrueInterestRequest(id, cycle))
            .map(ResponseEntity::ok);
    }

    /**
     * Transitions a loan to overdue status and calculates penalties.
     *
     * @param id the loan ID
     * @param asOf the date to mark as overdue
     * @return a Mono with the updated loan response
     */
    @PostMapping("/{id}/mark-overdue")
    @Operation(summary = "Mark loan as overdue",
        description = "Transition a loan to overdue status"
            + " and calculate penalties")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200",
            description = "Loan marked overdue successfully"),
        @ApiResponse(responseCode = "404",
            description = "Loan not found")
    })
    public Mono<ResponseEntity<LoanResponse>> markOverdue(
            @PathVariable final UUID id,
            @RequestParam(required = false) final LocalDate asOf) {
        LocalDate date = asOf != null ? asOf : LocalDate.now();
        return markOverdueUseCase.execute(new MarkOverdueRequest(id, date))
            .map(ResponseEntity::ok);
    }

    /**
     * Records a repayment on a loan.
     *
     * @param id the loan ID
     * @param request the record repayment request
     * @return a Mono with the repayment response
     */
    @PostMapping("/{id}/repayments")
    @Operation(summary = "Record loan repayment",
        description = "Record a member repayment on a loan")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201",
            description = "Repayment recorded successfully"),
        @ApiResponse(responseCode = "400",
            description = "Invalid request data"),
        @ApiResponse(responseCode = "404",
            description = "Loan not found"),
        @ApiResponse(responseCode = "409",
            description = "Invalid loan state")
    })
    public Mono<ResponseEntity<RepaymentResponse>> recordRepayment(
            @PathVariable final UUID id,
            @RequestBody final RecordRepaymentRequest request) {
        RecordRepaymentRequest requestWithId =
            new RecordRepaymentRequest(id, request.amount(),
                request.description());
        return recordRepaymentUseCase.execute(requestWithId)
            .map(response -> ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response));
    }
}
