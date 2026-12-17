package com.lendledger.repository;

import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Database access for BOTH money and item records.
 * <p>
 * Because Transaction uses JOINED inheritance, a query on Transaction automatically
 * returns MoneyTransaction and ItemTransaction objects (polymorphic query).
 * <p>
 * JpaSpecificationExecutor gives us findAll(Specification, Pageable) so we can
 * build the search filters dynamically (see {@link TransactionSpecifications}).
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long>,
        JpaSpecificationExecutor<Transaction> {

    /**
     * Filtered + paged list. @EntityGraph loads the contact in the same SQL query
     * so we avoid the "N+1 queries" problem when we show the contact name.
     */
    @Override
    @EntityGraph(attributePaths = {"contact", "contact.linkedUser", "owner"})
    Page<Transaction> findAll(Specification<Transaction> spec, Pageable pageable);

    /** Same, without paging (dashboard statistics and Excel report, Update 3). */
    @Override
    @EntityGraph(attributePaths = {"contact", "contact.linkedUser", "owner"})
    List<Transaction> findAll(Specification<Transaction> spec, Sort sort);

    /** Load one record only if it belongs to this owner. */
    @Query("select t from Transaction t join fetch t.contact where t.id = :id and t.owner.id = :ownerId")
    Optional<Transaction> findByIdAndOwnerId(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /** Used to stop deleting a contact that still has records. */
    boolean existsByContactId(Long contactId);

    // ---------- Update 2 ----------

    /**
     * Load a record that this user may SEE: they are the owner OR the counterparty
     * (the registered user behind the contact).
     */
    @Query("select t from Transaction t join fetch t.owner join fetch t.contact c left join fetch c.linkedUser lu "
            + "where t.id = :id and (t.owner.id = :userId or lu.id = :userId)")
    Optional<Transaction> findVisibleTo(@Param("id") Long id, @Param("userId") Long userId);

    /** Load a record together with owner, contact and counterparty (used by the notification listener). */
    @Query("select t from Transaction t join fetch t.owner join fetch t.contact c left join fetch c.linkedUser "
            + "where t.id = :id")
    Optional<Transaction> findWithParties(@Param("id") Long id);

    /** Open records whose due date is already in the past (the scheduler marks them OVERDUE). */
    @Query("select t from Transaction t where t.status in :statuses and t.dueDate < :today")
    List<Transaction> findPastDue(@Param("statuses") Collection<TransactionStatus> statuses,
                                  @Param("today") LocalDate today);

    /** Open records due on a given day that did not get a reminder today yet. */
    @Query("select t from Transaction t where t.status in :statuses and t.dueDate = :dueDate "
            + "and (t.lastReminderDate is null or t.lastReminderDate < :today)")
    List<Transaction> findDueOnWithoutReminder(@Param("statuses") Collection<TransactionStatus> statuses,
                                               @Param("dueDate") LocalDate dueDate,
                                               @Param("today") LocalDate today);

    // ---------- Update 3: admin overview ----------

    /** How many records each of these users owns. */
    @Query("select t.owner.id as userId, count(t) as total from Transaction t "
            + "where t.owner.id in :userIds group by t.owner.id")
    List<UserCount> countByOwners(@Param("userIds") List<Long> userIds);

    /** Number of records in each status (whole system). */
    @Query("select t.status as status, count(t) as total from Transaction t group by t.status")
    List<StatusCount> countByStatus();
}
