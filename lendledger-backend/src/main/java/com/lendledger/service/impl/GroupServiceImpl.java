package com.lendledger.service.impl;

import com.lendledger.dto.group.CreateGroupRequest;
import com.lendledger.dto.group.GroupDetailResponse;
import com.lendledger.dto.group.GroupMemberResponse;
import com.lendledger.dto.group.GroupSummaryResponse;
import com.lendledger.dto.group.UpdateGroupRequest;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.User;
import com.lendledger.event.GroupMemberAddedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.GroupMapper;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.GroupService;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.group.GroupBalanceCalculator;
import com.lendledger.service.group.GroupBalanceCalculator.Balance;
import com.lendledger.util.DisplayFormat;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Group logic: create, members, balances, delete.
 * Balances are always calculated from the ledger (expenses + settlements); they are never stored.
 */
@Service
public class GroupServiceImpl implements GroupService {

    private final ExpenseGroupRepository groupRepository;
    private final GroupExpenseRepository expenseRepository;
    private final GroupSettlementRepository settlementRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final GroupAccess groupAccess;
    private final GroupMapper groupMapper;
    private final ApplicationEventPublisher eventPublisher;

    public GroupServiceImpl(ExpenseGroupRepository groupRepository, GroupExpenseRepository expenseRepository,
                            GroupSettlementRepository settlementRepository, UserRepository userRepository,
                            ContactRepository contactRepository, GroupAccess groupAccess, GroupMapper groupMapper,
                            ApplicationEventPublisher eventPublisher) {
        this.groupRepository = groupRepository;
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.userRepository = userRepository;
        this.contactRepository = contactRepository;
        this.groupAccess = groupAccess;
        this.groupMapper = groupMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupSummaryResponse> list(Long userId) {
        List<GroupSummaryResponse> result = new ArrayList<>();
        for (ExpenseGroup group : groupRepository.findAllForMember(userId)) {
            List<GroupExpense> expenses = expenseRepository.findByGroup(group.getId());
            List<Balance> balances = balancesOf(group, expenses);
            result.add(groupMapper.toSummary(group, userId, GroupBalanceCalculator.totalExpenses(expenses),
                    GroupBalanceCalculator.netOf(balances, userId)));
        }
        return result;
    }

    @Override
    @Transactional
    public GroupDetailResponse create(Long userId, CreateGroupRequest request) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        ExpenseGroup group = new ExpenseGroup(owner, request.name(), request.description());

        // the creator is already a member; ignore him and duplicates in the list
        Set<Long> memberIds = new LinkedHashSet<>(request.memberIds() == null ? List.of() : request.memberIds());
        memberIds.remove(userId);
        for (Long memberId : memberIds) {
            group.addMember(requireLinkedUser(userId, memberId));
        }

        ExpenseGroup saved = groupRepository.save(group);
        for (Long memberId : memberIds) {
            eventPublisher.publishEvent(new GroupMemberAddedEvent(saved.getId(), memberId, userId));   // Observer
        }
        return toDetail(saved, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupDetailResponse get(Long userId, Long groupId) {
        return toDetail(groupAccess.requireMember(groupId, userId), userId);
    }

    @Override
    @Transactional
    public GroupDetailResponse update(Long userId, Long groupId, UpdateGroupRequest request) {
        ExpenseGroup group = groupAccess.requireOwner(groupId, userId, "edit the group");
        group.rename(request.name(), request.description());
        return toDetail(group, userId);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long groupId) {
        ExpenseGroup group = groupAccess.requireOwner(groupId, userId, "delete the group");
        List<Balance> balances = balancesOf(group, expenseRepository.findByGroup(groupId));
        if (balances.stream().anyMatch(b -> !b.isSettled())) {
            throw new BusinessRuleException("Settle all balances before deleting the group");
        }
        // children first (bulk deletes), then the group itself (its members are removed by cascade)
        expenseRepository.deleteSharesOfGroup(groupId);
        expenseRepository.deleteByGroup(groupId);
        settlementRepository.deleteByGroup(groupId);
        groupRepository.delete(group);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupMemberResponse> candidates(Long userId, Long groupId) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        return linkedUsersOf(userId).values().stream()
                .filter(u -> !group.isMember(u.getId()))
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(groupMapper::toCandidate)
                .toList();
    }

    @Override
    @Transactional
    public GroupDetailResponse addMember(Long userId, Long groupId, Long newMemberId) {
        ExpenseGroup group = groupAccess.requireOwner(groupId, userId, "add members");
        group.addMember(requireLinkedUser(userId, newMemberId));
        groupRepository.saveAndFlush(group);
        eventPublisher.publishEvent(new GroupMemberAddedEvent(groupId, newMemberId, userId));
        return toDetail(group, userId);
    }

    @Override
    @Transactional
    public void removeMember(Long userId, Long groupId, Long memberId) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        boolean leaving = userId.equals(memberId);
        if (!leaving && !group.isOwnedBy(userId)) {
            throw new ForbiddenException("Only the group owner can remove other members");
        }
        if (!group.isMember(memberId)) {
            throw new ResourceNotFoundException("This user is not a member of the group");
        }

        List<Balance> balances = balancesOf(group, expenseRepository.findByGroup(groupId));
        BigDecimal net = GroupBalanceCalculator.netOf(balances, memberId);
        if (net.signum() != 0) {
            throw new BusinessRuleException(leaving
                    ? "Your balance is " + DisplayFormat.taka(net) + ". It must be zero before you can leave the group."
                    : "This member's balance is " + DisplayFormat.taka(net) + ". It must be zero before removing them.");
        }
        group.removeMember(memberId);
    }

    // ===================== helpers =====================

    private GroupDetailResponse toDetail(ExpenseGroup group, Long viewerId) {
        List<GroupExpense> expenses = expenseRepository.findByGroup(group.getId());
        List<Balance> balances = balancesOf(group, expenses);
        return groupMapper.toDetail(group, viewerId, balances, GroupBalanceCalculator.totalExpenses(expenses),
                expenses.size(), GroupBalanceCalculator.netOf(balances, viewerId));
    }

    private List<Balance> balancesOf(ExpenseGroup group, List<GroupExpense> expenses) {
        List<GroupSettlement> settlements = settlementRepository.findByGroup(group.getId());
        return GroupBalanceCalculator.calculate(group.getMemberUsers(), expenses, settlements);
    }

    /**
     * Registered users connected to me by a linked contact, in either address book
     * (the same rule as chat).
     */
    private Map<Long, User> linkedUsersOf(Long userId) {
        Map<Long, User> users = new LinkedHashMap<>();
        for (User u : contactRepository.findLinkedUsersOf(userId)) users.putIfAbsent(u.getId(), u);
        for (User u : contactRepository.findOwnersLinkedTo(userId)) users.putIfAbsent(u.getId(), u);
        users.remove(userId);
        return users;
    }

    /** The user must be a linked contact - checked before loading him, so ids of strangers stay hidden. */
    private User requireLinkedUser(Long userId, Long otherId) {
        if (!contactRepository.areLinked(userId, otherId)) {
            throw new BusinessRuleException("You can only add people who are your linked contacts");
        }
        return userRepository.findById(otherId)
                .orElseThrow(() -> new ResourceNotFoundException("User", otherId));
    }
}
