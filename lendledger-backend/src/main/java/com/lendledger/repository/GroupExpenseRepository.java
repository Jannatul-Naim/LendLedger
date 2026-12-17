package com.lendledger.repository;

import com.lendledger.entity.GroupExpense;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Database access for group expenses (and, for deleting a whole group, their shares).
 * The shares of each expense are loaded lazily in batches
 * ({@code hibernate.default_batch_fetch_size}), so listing expenses needs only a few queries.
 */
public interface GroupExpenseRepository extends JpaRepository<GroupExpense, Long> {

    /** All expenses of a group, newest first. */
    @EntityGraph(attributePaths = {"paidBy", "createdBy"})
    @Query("select e from GroupExpense e where e.group.id = :groupId order by e.expenseDate desc, e.id desc")
    List<GroupExpense> findByGroup(@Param("groupId") Long groupId);

    /** One expense, only if it belongs to this group. */
    @EntityGraph(attributePaths = {"group", "group.owner", "createdBy"})
    @Query("select e from GroupExpense e where e.id = :expenseId and e.group.id = :groupId")
    Optional<GroupExpense> findInGroup(@Param("expenseId") Long expenseId, @Param("groupId") Long groupId);

    /** Step 1 of deleting a group: remove all shares of its expenses. */
    @Modifying
    @Query("delete from ExpenseShare s where s.expense.id in "
            + "(select e.id from GroupExpense e where e.group.id = :groupId)")
    int deleteSharesOfGroup(@Param("groupId") Long groupId);

    /** Step 2 of deleting a group: remove its expenses. */
    @Modifying
    @Query("delete from GroupExpense e where e.group.id = :groupId")
    int deleteByGroup(@Param("groupId") Long groupId);
}
