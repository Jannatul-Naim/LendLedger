package com.lendledger.controller;

import com.lendledger.dto.transaction.RepaymentRequest;
import com.lendledger.dto.transaction.RepaymentResponse;
import com.lendledger.dto.transaction.ReturnItemRequest;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.TransactionActionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Actions on an existing record (Update 2). Each returns the updated record.
 * <pre>
 * POST /api/transactions/{id}/repayments   owner        { amount, paidDate, note }
 * GET  /api/transactions/{id}/repayments   owner + other person
 * POST /api/transactions/{id}/return       owner        { conditionReturned, returnedDate }
 * POST /api/transactions/{id}/cancel       owner
 * POST /api/transactions/{id}/remind       owner        (max once per day)
 * POST /api/transactions/{id}/confirm      other person
 * POST /api/transactions/{id}/reject       other person
 * </pre>
 */
@RestController
@RequestMapping("/api/transactions/{id}")
public class TransactionActionController {

    private final TransactionActionService actionService;

    public TransactionActionController(TransactionActionService actionService) {
        this.actionService = actionService;
    }

    @PostMapping("/repayments")
    public ResponseEntity<TransactionResponse> addRepayment(@AuthenticationPrincipal UserPrincipal principal,
                                                            @PathVariable Long id,
                                                            @Valid @RequestBody RepaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(actionService.addRepayment(principal.getId(), id, request));
    }

    @GetMapping("/repayments")
    public List<RepaymentResponse> listRepayments(@AuthenticationPrincipal UserPrincipal principal,
                                                  @PathVariable Long id) {
        return actionService.listRepayments(principal.getId(), id);
    }

    @PostMapping("/return")
    public TransactionResponse markReturned(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                            @Valid @RequestBody ReturnItemRequest request) {
        return actionService.markReturned(principal.getId(), id, request);
    }

    @PostMapping("/cancel")
    public TransactionResponse cancel(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return actionService.cancel(principal.getId(), id);
    }

    @PostMapping("/remind")
    public TransactionResponse remind(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return actionService.sendReminder(principal.getId(), id);
    }

    @PostMapping("/confirm")
    public TransactionResponse confirm(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return actionService.confirm(principal.getId(), id);
    }

    @PostMapping("/reject")
    public TransactionResponse reject(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return actionService.reject(principal.getId(), id);
    }
}
