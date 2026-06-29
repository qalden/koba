package tz.co.kobatrust.identity_group.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.AssignRoleRequest;
import tz.co.kobatrust.identity_group.api.dto.request.CreateGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.api.dto.response.GroupRoleResponse;
import tz.co.kobatrust.identity_group.application.usecase.AssignRoleUseCase;
import tz.co.kobatrust.identity_group.application.usecase.CreateGroupUseCase;

@RestController
@RequestMapping("/api/groups")
@Tag(name = "Groups", description = "Group management endpoints")
public class GroupController {

    private final CreateGroupUseCase createGroupUseCase;
    private final AssignRoleUseCase assignRoleUseCase;

    public GroupController(
        CreateGroupUseCase createGroupUseCase,
        AssignRoleUseCase assignRoleUseCase
    ) {
        this.createGroupUseCase = createGroupUseCase;
        this.assignRoleUseCase = assignRoleUseCase;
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
