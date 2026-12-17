package com.lendledger.service;

import com.lendledger.dto.group.CreateExpenseRequest;
import com.lendledger.dto.group.CreateSettlementRequest;
import com.lendledger.dto.group.GroupExpenseResponse;
import com.lendledger.dto.group.GroupSettlementResponse;

import java.util.List;

/**
 * Expenses and settlements inside a group (Update 3). Every group member may add them;
 * the person who added one, or the group owner, may delete it.
 */
public interface GroupExpenseService {

    List<GroupExpenseResponse> expenses(Long userId, Long groupId);

    /** Split the amount with the chosen SplitStrategy and save the expense. */
    GroupExpenseResponse addExpense(Long userId, Long groupId, CreateExpenseRequest request);

    void deleteExpense(Long userId, Long groupId, Long expenseId);

    List<GroupSettlementResponse> settlements(Long userId, Long groupId);

    /** Record "A paid B back". The person recording must be A or B. */
    GroupSettlementResponse addSettlement(Long userId, Long groupId, CreateSettlementRequest request);

    void deleteSettlement(Long userId, Long groupId, Long settlementId);
}
