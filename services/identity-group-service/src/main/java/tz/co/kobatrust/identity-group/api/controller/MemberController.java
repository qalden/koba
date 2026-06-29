package tz.co.kobatrust.identity_group.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.CreateMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.request.GetMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.request.ListMembersInGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.request.SuspendMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.CreateMemberUseCase;
import tz.co.kobatrust.identity_group.application.usecase.GetMemberUseCase;
import tz.co.kobatrust.identity_group.application.usecase.ListMembersInGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.SuspendMemberUseCase;

@RestController
@RequestMapping("/api/members")
@Tag(name = "Members", description = "Member management endpoints")
public class MemberController {

    private final CreateMemberUseCase createMemberUseCase;
    private final GetMemberUseCase getMemberUseCase;
    private final ListMembersInGroupUseCase listMembersInGroupUseCase;
    private final SuspendMemberUseCase suspendMemberUseCase;

    public MemberController(
        CreateMemberUseCase createMemberUseCase,
        GetMemberUseCase getMemberUseCase,
        ListMembersInGroupUseCase listMembersInGroupUseCase,
        SuspendMemberUseCase suspendMemberUseCase
    ) {
        this.createMemberUseCase = createMemberUseCase;
        this.getMemberUseCase = getMemberUseCase;
        this.listMembersInGroupUseCase = listMembersInGroupUseCase;
        this.suspendMemberUseCase = suspendMemberUseCase;
    }

    @PostMapping
    @Operation(summary = "Create a new member", description = "Create a new member in a group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Member created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public Mono<ResponseEntity<MemberResponse>> createMember(@RequestBody CreateMemberRequest request) {
        return createMemberUseCase.execute(request)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get member by ID", description = "Retrieve a member's details by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Member found"),
        @ApiResponse(responseCode = "404", description = "Member not found")
    })
    public Mono<ResponseEntity<MemberResponse>> getMember(@PathVariable UUID id) {
        return getMemberUseCase.execute(new GetMemberRequest(id))
            .map(ResponseEntity::ok);
    }

    @GetMapping("/group/{groupId}")
    @Operation(summary = "List members in a group", description = "Get all members in a specific group")
    @ApiResponse(responseCode = "200", description = "Members list retrieved")
    public Flux<MemberResponse> listMembersInGroup(@PathVariable UUID groupId) {
        return listMembersInGroupUseCase.execute(new ListMembersInGroupRequest(groupId));
    }

    @PutMapping("/{id}/suspend")
    @Operation(summary = "Suspend a member", description = "Mark a member as suspended")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Member suspended successfully"),
        @ApiResponse(responseCode = "404", description = "Member not found")
    })
    public Mono<ResponseEntity<MemberResponse>> suspendMember(@PathVariable UUID id) {
        return suspendMemberUseCase.execute(new SuspendMemberRequest(id))
            .map(ResponseEntity::ok);
    }
}
