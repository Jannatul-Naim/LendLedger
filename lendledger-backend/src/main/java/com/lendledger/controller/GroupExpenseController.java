package com.lendledger.controller;

import com.lendledger.dto.group.CreateExpenseRequest;
import com.lendledger.dto.group.CreateSettlementRequest;
import com.lendledger.dto.group.GroupExpenseResponse;
import com.lendledger.dto.group.GroupSettlementResponse;
import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.GroupExpenseService;
import com.lendledger.service.SettleUpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Money inside a group.
 * <pre>
 * GET    /api/groups/{id}/expenses
 * POST   /api/groups/{id}/expenses                 { description, amount, paidByUserId, expenseDate,
 *                                                     splitType, shares:[{userId, value}], note }
 * DELETE /api/groups/{id}/expenses/{expenseId}
 * GET    /api/groups/{id}/settlements
 * POST   /api/groups/{id}/settlements              { fromUserId, toUserId, amount, settledDate, note }
 * DELETE /api/groups/{id}/settlements/{settlementId}
 * GET    /api/groups/{id}/settle-up                 suggested payments (Python service)
 * </pre>
 */
@RestController
@RequestMapping("/api/groups/{groupId}")
public class GroupExpenseController {

    private final GroupExpenseService groupExpenseService;
    private final SettleUpService settleUpService;

    public GroupExpenseController(GroupExpenseService groupExpenseService, SettleUpService settleUpService) {
        this.groupExpenseService = groupExpenseService;
        this.settleUpService = settleUpService;
    }

    @GetMapping("/expenses")
    public List<GroupExpenseResponse> expenses(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable Long groupId) {
        return groupExpenseService.expenses(principal.getId(), groupId);
    }

    @PostMapping("/expenses")
    public ResponseEntity<GroupExpenseResponse> addExpense(@AuthenticationPrincipal UserPrincipal principal,
                                                           @PathVariable Long groupId,
                                                           @Valid @RequestBody CreateExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupExpenseService.addExpense(principal.getId(), groupId, request));
    }

    @DeleteMapping("/expenses/{expenseId}")
    public ResponseEntity<Void> deleteExpense(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable Long groupId, @PathVariable Long expenseId) {
        groupExpenseService.deleteExpense(principal.getId(), groupId, expenseId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/settlements")
    public List<GroupSettlementResponse> settlements(@AuthenticationPrincipal UserPrincipal principal,
                                                     @PathVariable Long groupId) {
        return groupExpenseService.settlements(principal.getId(), groupId);
    }

    @PostMapping("/settlements")
    public ResponseEntity<GroupSettlementResponse> addSettlement(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @PathVariable Long groupId,
                                                                 @Valid @RequestBody CreateSettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupExpenseService.addSettlement(principal.getId(), groupId, request));
    }

    @DeleteMapping("/settlements/{settlementId}")
    public ResponseEntity<Void> deleteSettlement(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Long groupId, @PathVariable Long settlementId) {
        groupExpenseService.deleteSettlement(principal.getId(), groupId, settlementId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/settle-up")
    public SettleUpResponse settleUp(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long groupId) {
        return settleUpService.settleUp(principal.getId(), groupId);
    }
}
