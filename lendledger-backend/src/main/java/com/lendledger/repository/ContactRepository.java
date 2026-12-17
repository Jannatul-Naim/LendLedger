package com.lendledger.repository;

import com.lendledger.entity.Contact;
import com.lendledger.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Database access for contacts. Every query is filtered by owner id,
 * so a user can never read another user's address book.
 */
public interface ContactRepository extends JpaRepository<Contact, Long> {

    /** Load one contact only if it belongs to this owner. */
    @Query("select c from Contact c left join fetch c.linkedUser "
            + "where c.id = :id and c.owner.id = :ownerId")
    Optional<Contact> findByIdAndOwnerId(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /**
     * Search the owner's contacts by name, phone or email (case-insensitive).
     * If {@code search} is null every contact is returned. Sorted by name.
     */
    @Query("select c from Contact c left join fetch c.linkedUser "
            + "where c.owner.id = :ownerId and ("
            + "  :search is null "
            + "  or lower(c.name) like lower(concat('%', :search, '%')) "
            + "  or c.phone like concat('%', :search, '%') "
            + "  or lower(c.email) like lower(concat('%', :search, '%'))) "
            + "order by c.name asc")
    List<Contact> search(@Param("ownerId") Long ownerId, @Param("search") String search);

    /** Duplicate check for phone inside one owner's contacts (excludeId = contact being edited, or null). */
    @Query("select count(c) > 0 from Contact c where c.owner.id = :ownerId and c.phone = :phone "
            + "and (:excludeId is null or c.id <> :excludeId)")
    boolean phoneExistsForOwner(@Param("ownerId") Long ownerId, @Param("phone") String phone,
                                @Param("excludeId") Long excludeId);

    /** Duplicate check for email inside one owner's contacts. */
    @Query("select count(c) > 0 from Contact c where c.owner.id = :ownerId and lower(c.email) = lower(:email) "
            + "and (:excludeId is null or c.id <> :excludeId)")
    boolean emailExistsForOwner(@Param("ownerId") Long ownerId, @Param("email") String email,
                                @Param("excludeId") Long excludeId);

    /**
     * When a new user registers, find other people's contacts that have the same
     * email or phone so we can link them automatically.
     */
    @Query("select c from Contact c where c.linkedUser is null and c.owner.id <> :userId and ("
            + "(:email is not null and lower(c.email) = lower(:email)) "
            + "or (:phone is not null and c.phone = :phone))")
    List<Contact> findUnlinkedMatching(@Param("userId") Long userId, @Param("email") String email,
                                       @Param("phone") String phone);

    // ---------- Update 2: chat partners ----------

    /** Registered users that are in MY address book (my linked contacts). */
    @Query("select distinct c.linkedUser from Contact c where c.owner.id = :ownerId and c.linkedUser is not null")
    List<User> findLinkedUsersOf(@Param("ownerId") Long ownerId);

    /** Users who have ME as a linked contact in THEIR address book. */
    @Query("select distinct c.owner from Contact c where c.linkedUser.id = :userId")
    List<User> findOwnersLinkedTo(@Param("userId") Long userId);

    /** Are these two users connected by a linked contact (in either address book)? */
    @Query("select count(c) > 0 from Contact c where "
            + "(c.owner.id = :userA and c.linkedUser.id = :userB) or "
            + "(c.owner.id = :userB and c.linkedUser.id = :userA)")
    boolean areLinked(@Param("userA") Long userA, @Param("userB") Long userB);

    // ---------- Update 3 ----------

    /** Admin: how many contacts each of these users has. */
    @Query("select c.owner.id as userId, count(c) as total from Contact c "
            + "where c.owner.id in :userIds group by c.owner.id")
    List<UserCount> countByOwners(@Param("userIds") List<Long> userIds);
}
