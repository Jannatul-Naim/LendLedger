package com.lendledger.service;

import com.lendledger.dto.group.CreateGroupRequest;
import com.lendledger.dto.group.GroupDetailResponse;
import com.lendledger.dto.group.GroupMemberResponse;
import com.lendledger.dto.group.GroupSummaryResponse;
import com.lendledger.dto.group.UpdateGroupRequest;

import java.util.List;

/**
 * Expense groups and their members (Update 3).
 * Only members can see a group; only the owner can rename/delete it and add or remove others.
 * Members can be added only if they are LINKED contacts (registered users you know).
 */
public interface GroupService {

    List<GroupSummaryResponse> list(Long userId);

    GroupDetailResponse create(Long userId, CreateGroupRequest request);

    GroupDetailResponse get(Long userId, Long groupId);

    GroupDetailResponse update(Long userId, Long groupId, UpdateGroupRequest request);

    /** Owner only, and only when every balance is zero. */
    void delete(Long userId, Long groupId);

    /** Linked contacts of the user who are not members yet. */
    List<GroupMemberResponse> candidates(Long userId, Long groupId);

    GroupDetailResponse addMember(Long userId, Long groupId, Long newMemberId);

    /**
     * The owner removes a member, or a member removes himself (= leaves the group).
     * Only possible when that person's balance is zero.
     */
    void removeMember(Long userId, Long groupId, Long memberId);
}
