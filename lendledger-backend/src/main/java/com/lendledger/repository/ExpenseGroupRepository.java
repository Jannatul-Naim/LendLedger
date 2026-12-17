package com.lendledger.repository;

import com.lendledger.entity.ExpenseGroup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Database access for expense groups.
 * Every "find" checks membership, so a user can only ever load groups he belongs to.
 */
public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroup, Long> {

    /** All groups the user is a member of, newest first. */
    @EntityGraph(attributePaths = {"owner"})
    @Query("select g from ExpenseGroup g where exists "
            + "(select m from GroupMember m where m.group = g and m.user.id = :userId) "
            + "order by g.createdAt desc, g.id desc")
    List<ExpenseGroup> findAllForMember(@Param("userId") Long userId);

    /** One group, only if the user is a member (members and their users are loaded too). */
    @EntityGraph(attributePaths = {"owner", "members", "members.user"})
    @Query("select g from ExpenseGroup g where g.id = :groupId and exists "
            + "(select m from GroupMember m where m.group = g and m.user.id = :userId)")
    Optional<ExpenseGroup> findForMember(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /** Admin: how many groups each of these users belongs to. */
    @Query("select m.user.id as userId, count(m) as total from GroupMember m "
            + "where m.user.id in :userIds group by m.user.id")
    List<UserCount> countMembershipsByUser(@Param("userIds") List<Long> userIds);
}
