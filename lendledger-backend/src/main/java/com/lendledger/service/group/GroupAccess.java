package com.lendledger.service.group;

import com.lendledger.entity.ExpenseGroup;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.repository.ExpenseGroupRepository;
import org.springframework.stereotype.Component;

/**
 * The two access rules for groups, used by all group services:
 * <ul>
 *   <li>not a member: 404 (we do not even tell that the group exists),</li>
 *   <li>a member but not the owner, for owner-only actions: 403.</li>
 * </ul>
 */
@Component
public class GroupAccess {

    private final ExpenseGroupRepository groupRepository;

    public GroupAccess(ExpenseGroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    /** Load the group (with its members) or throw 404 if the user is not a member. */
    public ExpenseGroup requireMember(Long groupId, Long userId) {
        return groupRepository.findForMember(groupId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
    }

    /** Load the group and check the user is its owner (404 if not a member, 403 if not the owner). */
    public ExpenseGroup requireOwner(Long groupId, Long userId, String action) {
        ExpenseGroup group = requireMember(groupId, userId);
        if (!group.isOwnedBy(userId)) {
            throw new ForbiddenException("Only the group owner can " + action);
        }
        return group;
    }
}
