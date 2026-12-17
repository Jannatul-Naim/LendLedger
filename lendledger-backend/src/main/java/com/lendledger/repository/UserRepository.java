package com.lendledger.repository;

import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Database access for users. Spring Data generates the SQL from the method names.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    /** Is this phone used by ANOTHER user? (used when a user edits their own profile) */
    @Query("select count(u) > 0 from User u where u.phone = :phone and u.id <> :userId")
    boolean phoneUsedByOtherUser(@Param("phone") String phone, @Param("userId") Long userId);

    /** Admin overview (Update 3): how many users have this role. */
    long countByRole(Role role);

    /** Admin user list: search by name, email or phone (null = everyone). */
    @Query("select u from User u where :search is null "
            + "or lower(u.fullName) like lower(concat('%', :search, '%')) "
            + "or lower(u.email) like lower(concat('%', :search, '%')) "
            + "or u.phone like concat('%', :search, '%')")
    Page<User> search(@Param("search") String search, Pageable pageable);
}
