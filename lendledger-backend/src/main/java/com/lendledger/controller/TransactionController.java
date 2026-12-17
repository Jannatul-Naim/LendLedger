package com.lendledger.controller;

import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.transaction.CreateItemTransactionRequest;
import com.lendledger.dto.transaction.CreateMoneyTransactionRequest;
import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.dto.transaction.UpdateTransactionRequest;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Money and item lend/borrow records.
 * <pre>
 * POST   /api/transactions/money   (JSON)
 * POST   /api/transactions/item    (multipart/form-data, optional "photo" file)
 * GET    /api/transactions?type=&amp;direction=&amp;status=&amp;contactId=&amp;from=&amp;to=&amp;q=&amp;page=&amp;size=&amp;sort=
 * GET    /api/transactions/shared  (Update 2: records where I am the other person)
 * GET    /api/transactions/{id}    (owner or the other person)
 * PUT    /api/transactions/{id}    (JSON)
 * DELETE /api/transactions/{id}
 * </pre>
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping(value = "/money", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TransactionResponse> createMoney(@AuthenticationPrincipal UserPrincipal principal,
                                                           @Valid @RequestBody CreateMoneyTransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.createMoney(principal.getId(), request));
    }

    /**
     * The text fields arrive as form fields and are bound into the request record by
     * {@code @ModelAttribute}; the optional image arrives as the "photo" part.
     */
    @PostMapping(value = "/item", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TransactionResponse> createItem(@AuthenticationPrincipal UserPrincipal principal,
                                                          @Valid @ModelAttribute CreateItemTransactionRequest request,
                                                          @RequestParam(value = "photo", required = false) MultipartFile photo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.createItem(principal.getId(), request, photo));
    }

    /**
     * Default: page 0, 10 per page, newest transaction date first.
     * Example sort values: sort=transactionDate,desc  sort=dueDate,asc  sort=contact.name,asc
     */
    @GetMapping
    public PageResponse<TransactionResponse> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @ModelAttribute TransactionFilter filter,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return transactionService.search(principal.getId(), filter, pageable);
    }

    /**
     * "Shared with me": records other users created with me as their linked contact.
     * Here direction=LEND means "I lent" (seen from my side).
     */
    @GetMapping("/shared")
    public PageResponse<TransactionResponse> shared(
            @AuthenticationPrincipal UserPrincipal principal,
            @ModelAttribute TransactionFilter filter,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return transactionService.searchShared(principal.getId(), filter, pageable);
    }

    @GetMapping("/{id}")
    public TransactionResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return transactionService.get(principal.getId(), id);
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                      @Valid @RequestBody UpdateTransactionRequest request) {
        return transactionService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        transactionService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
