package com.lendledger.service;

import com.lendledger.dto.transaction.RepaymentRequest;
import com.lendledger.dto.transaction.RepaymentResponse;
import com.lendledger.dto.transaction.ReturnItemRequest;
import com.lendledger.dto.transaction.TransactionResponse;

import java.util.List;

/**
 * Things that happen to a record AFTER it was created (Update 2):
 * repayments, returns, confirmation by the other person, cancelling and reminders.
 * <p>
 * Who may do what:
 * <ul>
 *   <li>OWNER (the person who wrote the record): repayment, return, cancel, send reminder</li>
 *   <li>COUNTERPARTY (the linked user on the other side): confirm, reject</li>
 *   <li>both: read the repayment history</li>
 * </ul>
 */
public interface TransactionActionService {

    TransactionResponse addRepayment(Long userId, Long transactionId, RepaymentRequest request);

    List<RepaymentResponse> listRepayments(Long userId, Long transactionId);

    TransactionResponse markReturned(Long userId, Long transactionId, ReturnItemRequest request);

    TransactionResponse cancel(Long userId, Long transactionId);

    TransactionResponse confirm(Long userId, Long transactionId);

    TransactionResponse reject(Long userId, Long transactionId);

    TransactionResponse sendReminder(Long userId, Long transactionId);
}
