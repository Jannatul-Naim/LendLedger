package com.lendledger.service.impl;

import com.lendledger.dto.group.CreateExpenseRequest;
import com.lendledger.dto.group.CreateSettlementRequest;
import com.lendledger.dto.group.ExpenseShareRequest;
import com.lendledger.dto.group.GroupExpenseResponse;
import com.lendledger.dto.group.GroupSettlementResponse;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupExpense.ShareDraft;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.User;
import com.lendledger.event.GroupExpenseAddedEvent;
import com.lendledger.event.GroupSettlementAddedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.GroupMapper;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.service.GroupExpenseService;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.split.ShareAmount;
import com.lendledger.service.split.SplitPart;
import com.lendledger.service.split.SplitStrategy;
import com.lendledger.service.split.SplitStrategyResolver;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Adding and deleting group expenses and settlements.
 * <p>
 * STRATEGY PATTERN in action: {@link #addExpense} does not know how EQUAL, EXACT,
 * PERCENTAGE or SHARES splitting works - it asks the {@link SplitStrategyResolver}
 * for the right {@link SplitStrategy} and lets it calculate the shares.
 */
@Service
public class GroupExpenseServiceImpl implements GroupExpenseService {

    private final GroupExpenseRepository expenseRepository;
    private final GroupSettlementRepository settlementRepository;
    private final GroupAccess groupAccess;
    private final SplitStrategyResolver splitStrategyResolver;
    private final GroupMapper groupMapper;
    private final ApplicationEventPublisher eventPublisher;

    public GroupExpenseServiceImpl(GroupExpenseRepository expenseRepository,
                                   GroupSettlementRepository settlementRepository, GroupAccess groupAccess,
                                   SplitStrategyResolver splitStrategyResolver, GroupMapper groupMapper,
                                   ApplicationEventPublisher eventPublisher) {
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.groupAccess = groupAccess;
        this.splitStrategyResolver = splitStrategyResolver;
        this.groupMapper = groupMapper;
        this.eventPublisher = eventPublisher;
    }

    // ===================== expenses =====================

    @Override
    @Transactional(readOnly = true)
    public List<GroupExpenseResponse> expenses(Long userId, Long groupId) {
        groupAccess.requireMember(groupId, userId);
        return expenseRepository.findByGroup(groupId).stream()
                .map(e -> groupMapper.toExpense(e, userId))
                .toList();
    }

    @Override
    @Transactional
    public GroupExpenseResponse addExpense(Long userId, Long groupId, CreateExpenseRequest request) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        Map<Long, User> members = membersById(group);

        User payer = members.get(request.paidByUserId());
        if (payer == null) {
            throw new BusinessRuleException("The person who paid must be a group member");
        }
        for (ExpenseShareRequest share : request.shares()) {
            if (!members.containsKey(share.userId())) {
                throw new BusinessRuleException("Everyone in the split must be a group member");
            }
        }

        // Strategy: divide the amount
        SplitStrategy strategy = splitStrategyResolver.resolve(request.splitType());
        List<SplitPart> parts = request.shares().stream()
                .map(s -> new SplitPart(s.userId(), s.value()))
                .toList();
        List<ShareAmount> shares = strategy.split(request.amount(), parts);

        List<ShareDraft> drafts = shares.stream()
                .map(s -> new ShareDraft(members.get(s.userId()), s.amount(), s.splitValue()))
                .toList();
        GroupExpense expense = new GroupExpense(group, payer, members.get(userId), request.description(),
                request.amount(), request.expenseDate(), request.splitType(), request.note(), drafts);

        GroupExpense saved = expenseRepository.save(expense);
        eventPublisher.publishEvent(new GroupExpenseAddedEvent(saved.getId()));   // Observer
        return groupMapper.toExpense(saved, userId);
    }

    @Override
    @Transactional
    public void deleteExpense(Long userId, Long groupId, Long expenseId) {
        groupAccess.requireMember(groupId, userId);
        GroupExpense expense = expenseRepository.findInGroup(expenseId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", expenseId));
        if (!expense.canBeDeletedBy(userId)) {
            throw new ForbiddenException("Only the person who added this expense or the group owner can delete it");
        }
        expenseRepository.delete(expense);
    }

    // ===================== settlements =====================

    @Override
    @Transactional(readOnly = true)
    public List<GroupSettlementResponse> settlements(Long userId, Long groupId) {
        groupAccess.requireMember(groupId, userId);
        return settlementRepository.findByGroup(groupId).stream()
                .map(s -> groupMapper.toSettlement(s, userId))
                .toList();
    }

    @Override
    @Transactional
    public GroupSettlementResponse addSettlement(Long userId, Long groupId, CreateSettlementRequest request) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        Map<Long, User> members = membersById(group);

        User from = members.get(request.fromUserId());
        User to = members.get(request.toUserId());
        if (from == null || to == null) {
            throw new BusinessRuleException("Both people must be group members");
        }
        if (!userId.equals(from.getId()) && !userId.equals(to.getId())) {
            throw new ForbiddenException("You can only record payments that you made or received");
        }

        GroupSettlement saved = settlementRepository.save(new GroupSettlement(group, from, to, members.get(userId),
                request.amount(), request.settledDate(), request.note()));
        eventPublisher.publishEvent(new GroupSettlementAddedEvent(saved.getId()));   // Observer
        return groupMapper.toSettlement(saved, userId);
    }

    @Override
    @Transactional
    public void deleteSettlement(Long userId, Long groupId, Long settlementId) {
        groupAccess.requireMember(groupId, userId);
        GroupSettlement settlement = settlementRepository.findInGroup(settlementId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", settlementId));
        if (!settlement.canBeDeletedBy(userId)) {
            throw new ForbiddenException("Only the person who recorded this payment or the group owner can delete it");
        }
        settlementRepository.delete(settlement);
    }

    private static Map<Long, User> membersById(ExpenseGroup group) {
        return group.getMemberUsers().stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }
}
