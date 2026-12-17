package com.lendledger.service.impl;

import com.lendledger.dto.fastapi.SettleUpRequest;
import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.service.SettleUpService;
import com.lendledger.service.fastapi.FastApiClient;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.group.GroupBalanceCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Builds the raw ledger of a group and lets the Python service (pandas) work out
 * the balances and the fewest payments that settle everybody.
 * <p>
 * Former members who still appear in old expenses are sent too, otherwise
 * the numbers would not add up.
 */
@Service
public class SettleUpServiceImpl implements SettleUpService {

    private final GroupAccess groupAccess;
    private final GroupExpenseRepository expenseRepository;
    private final GroupSettlementRepository settlementRepository;
    private final FastApiClient fastApiClient;

    public SettleUpServiceImpl(GroupAccess groupAccess, GroupExpenseRepository expenseRepository,
                               GroupSettlementRepository settlementRepository, FastApiClient fastApiClient) {
        this.groupAccess = groupAccess;
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.fastApiClient = fastApiClient;
    }

    @Override
    @Transactional(readOnly = true)
    public SettleUpResponse settleUp(Long userId, Long groupId) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        List<GroupExpense> expenses = expenseRepository.findByGroup(groupId);
        List<GroupSettlement> settlements = settlementRepository.findByGroup(groupId);
        return fastApiClient.settleUp(buildRequest(group, expenses, settlements));
    }

    /** Turn the entities into the plain JSON the Python service expects. */
    static SettleUpRequest buildRequest(ExpenseGroup group, List<GroupExpense> expenses,
                                        List<GroupSettlement> settlements) {
        // everyone who appears in the ledger: current members + former members
        List<SettleUpRequest.Member> members = GroupBalanceCalculator
                .calculate(group.getMemberUsers(), expenses, settlements).stream()
                .map(b -> new SettleUpRequest.Member(b.user().getId(), b.user().getFullName()))
                .toList();

        List<SettleUpRequest.Expense> expenseRows = expenses.stream()
                .map(e -> new SettleUpRequest.Expense(e.getId(), e.getPaidBy().getId(), e.getAmount(),
                        e.getShares().stream()
                                .map(s -> new SettleUpRequest.Share(s.getUser().getId(), s.getAmount()))
                                .toList()))
                .toList();

        List<SettleUpRequest.Settlement> settlementRows = settlements.stream()
                .map(s -> new SettleUpRequest.Settlement(s.getFromUser().getId(), s.getToUser().getId(),
                        s.getAmount()))
                .toList();

        return new SettleUpRequest(members, expenseRows, settlementRows);
    }
}
