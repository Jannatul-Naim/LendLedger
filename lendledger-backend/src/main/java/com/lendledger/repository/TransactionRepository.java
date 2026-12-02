package com.lendledger.repository;

import com.lendledger.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
    @EntityGraph(attributePaths = {"contact"})
    Page<Transaction> findAll(Specification<Transaction> spec, Pageable pageable);

    /** Load one record only if it belongs to this owner. */
    @Query("select t from Transaction t join fetch t.contact where t.id = :id and t.owner.id = :ownerId")
    Optional<Transaction> findByIdAndOwnerId(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /** Used to stop deleting a contact that still has records. */
    boolean existsByContactId(Long contactId);
}
