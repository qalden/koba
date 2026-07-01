package tz.co.kobatrust.identity_group.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.AddMemberToGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.request.AssignRoleRequest;
import tz.co.kobatrust.identity_group.api.dto.request.CreateGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.request.UpdateGroupRulesRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.api.dto.response.GroupRoleResponse;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.AddMemberToGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.AssignRoleUseCase;
import tz.co.kobatrust.identity_group.application.usecase.CreateGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.GetGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.UpdateGroupRulesUseCase;

@RestController
@RequestMapping("/api/groups")
@Tag(name = "Groups", description = "Group management endpoints")
public class GroupController {

    private final CreateGroupUseCase createGroupUseCase;
    private final GetGroupUseCase getGroupUseCase;
    private final AssignRoleUseCase assignRoleUseCase;
    private final AddMemberToGroupUseCase addMemberToGroupUseCase;
    private final UpdateGroupRulesUseCase updateGroupRulesUseCase;

    public GroupController(
        CreateGroupUseCase createGroupUseCase,
        GetGroupUseCase getGroupUseCase,
        AssignRoleUseCase assignRoleUseCase,
        AddMemberToGroupUseCase addMemberToGroupUseCase,
        UpdateGroupRulesUseCase updateGroupRulesUseCase
    ) {
        this.createGroupUseCase = createGroupUseCase;
        this.getGroupUseCase = getGroupUseCase;
        this.assignRoleUseCase = assignRoleUseCase;
        this.addMemberToGroupUseCase = addMemberToGroupUseCase;
        this.updateGroupRulesUseCase = updateGroupRulesUseCase;
    }

    @PostMapping
    @Operation(summary = "Create a new group", description = "Create a new peer savings group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Group created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public Mono<ResponseEntity<GroupResponse>> createGroup(@RequestBody CreateGroupRequest request) {
        return createGroupUseCase.execute(request)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @GetMapping("/{groupId}")
    @Operation(summary = "Get group by ID", description = "Retrieve a group's details by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Group found"),
        @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public Mono<ResponseEntity<GroupResponse>> getGroup(@PathVariable UUID groupId) {
        return getGroupUseCase.execute(groupId)
            .map(ResponseEntity::ok);
    }

    @PostMapping("/{groupId}/members")
    @Operation(summary = "Add member to group", description = "Add an existing member to a group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Member added to group successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Member or group not found")
    })
    public Mono<ResponseEntity<MemberResponse>> addMemberToGroup(
        @PathVariable UUID groupId,
        @RequestBody AddMemberToGroupRequest request
    ) {
        AddMemberToGroupRequest adjustedRequest = new AddMemberToGroupRequest(groupId, request.memberId());
        return addMemberToGroupUseCase.execute(adjustedRequest)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @PutMapping("/{groupId}/rules")
    @Operation(summary = "Update group rules", description = "Update the rules (contribution amount, interest rate, etc.) for a group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Group rules updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public Mono<ResponseEntity<GroupResponse>> updateGroupRules(
        @PathVariable UUID groupId,
        @RequestBody UpdateGroupRulesRequest request
    ) {
        UpdateGroupRulesRequest adjustedRequest = new UpdateGroupRulesRequest(
            groupId,
            request.contributionAmount(),
            request.interestRatePercent(),
            request.penaltyPercentPerCycle(),
            request.cycleDays(),
            request.loanLimit()
        );
        return updateGroupRulesUseCase.execute(adjustedRequest)
            .map(ResponseEntity::ok);
    }

    @PostMapping("/{groupId}/roles")
    @Operation(summary = "Assign role to member", description = "Assign a role (MEMBER, TREASURER, ADMIN) to a member in a group")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Role assigned successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Member or group not found")
    })
    public Mono<ResponseEntity<GroupRoleResponse>> assignRole(
        @PathVariable UUID groupId,
        @RequestBody AssignRoleRequest request
    ) {
        return assignRoleUseCase.execute(request)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }
}
