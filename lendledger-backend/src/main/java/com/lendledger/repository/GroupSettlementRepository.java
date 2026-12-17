package com.lendledger.repository;

import com.lendledger.entity.GroupSettlement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Database access for group settlements ("A paid B back").
 */
public interface GroupSettlementRepository extends JpaRepository<GroupSettlement, Long> {

    /** All settlements of a group, newest first. */
    @EntityGraph(attributePaths = {"fromUser", "toUser", "createdBy"})
    @Query("select s from GroupSettlement s where s.group.id = :groupId order by s.settledDate desc, s.id desc")
    List<GroupSettlement> findByGroup(@Param("groupId") Long groupId);

    /** One settlement, only if it belongs to this group. */
    @EntityGraph(attributePaths = {"group", "group.owner", "createdBy"})
    @Query("select s from GroupSettlement s where s.id = :settlementId and s.group.id = :groupId")
    Optional<GroupSettlement> findInGroup(@Param("settlementId") Long settlementId, @Param("groupId") Long groupId);

    /** Used when a group is deleted. */
    @Modifying
    @Query("delete from GroupSettlement s where s.group.id = :groupId")
    int deleteByGroup(@Param("groupId") Long groupId);
}
