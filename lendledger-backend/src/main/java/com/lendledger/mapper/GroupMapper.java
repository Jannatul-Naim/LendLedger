package com.lendledger.mapper;

import com.lendledger.dto.group.ExpenseShareResponse;
import com.lendledger.dto.group.GroupDetailResponse;
import com.lendledger.dto.group.GroupExpenseResponse;
import com.lendledger.dto.group.GroupMemberResponse;
import com.lendledger.dto.group.GroupSettlementResponse;
import com.lendledger.dto.group.GroupSummaryResponse;
import com.lendledger.dto.group.MemberBalanceResponse;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupMember;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.User;
import com.lendledger.service.group.GroupBalanceCalculator.Balance;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Converts group entities into DTOs. Some fields depend on WHO is looking
 * (e.g. "owner" or "canDelete"), so most methods take the viewer's id.
 */
@Component
public class GroupMapper {

    public GroupSummaryResponse toSummary(ExpenseGroup group, Long viewerId, BigDecimal totalExpenses,
                                          BigDecimal myBalance) {
        return new GroupSummaryResponse(group.getId(), group.getName(), group.getDescription(),
                group.getOwner().getId(), group.getOwner().getFullName(), group.isOwnedBy(viewerId),
                group.getMembers().size(), totalExpenses, myBalance, group.getCreatedAt());
    }

    public GroupDetailResponse toDetail(ExpenseGroup group, Long viewerId, List<Balance> balances,
                                        BigDecimal totalExpenses, int expenseCount, BigDecimal myBalance) {
        return new GroupDetailResponse(group.getId(), group.getName(), group.getDescription(),
                group.getOwner().getId(), group.getOwner().getFullName(), group.isOwnedBy(viewerId),
                group.getCreatedAt(),
                group.getMembers().stream().map(m -> toMember(m, group)).toList(),
                balances.stream().map(this::toBalance).toList(),
                totalExpenses, expenseCount, myBalance);
    }

    public GroupMemberResponse toMember(GroupMember member, ExpenseGroup group) {
        User u = member.getUser();
        return new GroupMemberResponse(u.getId(), u.getFullName(), u.getEmail(), u.getProfilePhotoUrl(),
                group.isOwnedBy(u.getId()), member.getCreatedAt());
    }

    /** A user who could be added to the group (not a member yet). */
    public GroupMemberResponse toCandidate(User u) {
        return new GroupMemberResponse(u.getId(), u.getFullName(), u.getEmail(), u.getProfilePhotoUrl(),
                false, null);
    }

    public MemberBalanceResponse toBalance(Balance b) {
        return new MemberBalanceResponse(b.user().getId(), b.user().getFullName(), b.paid(), b.share(),
                b.settlementsSent(), b.settlementsReceived(), b.net(), b.member());
    }

    public GroupExpenseResponse toExpense(GroupExpense e, Long viewerId) {
        List<ExpenseShareResponse> shares = e.getShares().stream()
                .map(s -> new ExpenseShareResponse(s.getUser().getId(), s.getUser().getFullName(),
                        s.getAmount(), s.getSplitValue()))
                .toList();
        return new GroupExpenseResponse(e.getId(), e.getDescription(), e.getAmount(), e.getExpenseDate(),
                e.getSplitType(), e.getNote(),
                e.getPaidBy().getId(), e.getPaidBy().getFullName(),
                e.getCreatedBy().getId(), e.getCreatedBy().getFullName(),
                e.canBeDeletedBy(viewerId), shares, e.getCreatedAt());
    }

    public GroupSettlementResponse toSettlement(GroupSettlement s, Long viewerId) {
        return new GroupSettlementResponse(s.getId(),
                s.getFromUser().getId(), s.getFromUser().getFullName(),
                s.getToUser().getId(), s.getToUser().getFullName(),
                s.getAmount(), s.getSettledDate(), s.getNote(),
                s.getCreatedBy().getId(), s.getCreatedBy().getFullName(),
                s.canBeDeletedBy(viewerId), s.getCreatedAt());
    }
}
