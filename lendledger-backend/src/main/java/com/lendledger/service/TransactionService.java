package com.lendledger.service;

import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.transaction.CreateItemTransactionRequest;
import com.lendledger.dto.transaction.CreateMoneyTransactionRequest;
import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.dto.transaction.UpdateTransactionRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

/**
 * Money and item lend/borrow records of the logged-in user.
 */
public interface TransactionService {

    TransactionResponse createMoney(Long ownerId, CreateMoneyTransactionRequest request);

    /** @param photo optional item photo (may be null) */
    TransactionResponse createItem(Long ownerId, CreateItemTransactionRequest request, MultipartFile photo);

    PageResponse<TransactionResponse> search(Long ownerId, TransactionFilter filter, Pageable pageable);

    TransactionResponse get(Long ownerId, Long transactionId);

    TransactionResponse update(Long ownerId, Long transactionId, UpdateTransactionRequest request);

    /** Only allowed while the record is PENDING_CONFIRMATION or ACTIVE. */
    void delete(Long ownerId, Long transactionId);
}
