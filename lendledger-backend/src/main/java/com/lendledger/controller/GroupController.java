package com.lendledger.controller;

import com.lendledger.dto.group.AddMemberRequest;
import com.lendledger.dto.group.CreateGroupRequest;
import com.lendledger.dto.group.GroupDetailResponse;
import com.lendledger.dto.group.GroupMemberResponse;
import com.lendledger.dto.group.GroupSummaryResponse;
import com.lendledger.dto.group.UpdateGroupRequest;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Expense groups and members.
 * <pre>
 * GET    /api/groups                              my groups
 * POST   /api/groups                              { name, description, memberIds }
 * GET    /api/groups/{id}                         members + balances
 * PUT    /api/groups/{id}                         rename (owner)
 * DELETE /api/groups/{id}                         owner, only when everyone is settled
 * GET    /api/groups/{id}/candidates              linked contacts who are not members yet
 * POST   /api/groups/{id}/members                 { userId } (owner)
 * DELETE /api/groups/{id}/members/{userId}        owner removes / member leaves (balance must be 0)
 * </pre>
 */
@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<GroupSummaryResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return groupService.list(principal.getId());
    }

    @PostMapping
    public ResponseEntity<GroupDetailResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                      @Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.create(principal.getId(), request));
    }

    @GetMapping("/{id}")
    public GroupDetailResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return groupService.get(principal.getId(), id);
    }

    @PutMapping("/{id}")
    public GroupDetailResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                      @Valid @RequestBody UpdateGroupRequest request) {
        return groupService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        groupService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/candidates")
    public List<GroupMemberResponse> candidates(@AuthenticationPrincipal UserPrincipal principal,
                                                @PathVariable Long id) {
        return groupService.candidates(principal.getId(), id);
    }

    @PostMapping("/{id}/members")
    public GroupDetailResponse addMember(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                         @Valid @RequestBody AddMemberRequest request) {
        return groupService.addMember(principal.getId(), id, request.userId());
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable Long id, @PathVariable Long userId) {
        groupService.removeMember(principal.getId(), id, userId);
        return ResponseEntity.noContent().build();
    }
}
