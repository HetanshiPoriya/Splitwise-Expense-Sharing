package com.hetanshi.splitwise.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    /** Members of a group with their user rows loaded in the same query (avoids N+1 selects). */
    @Query("""
            SELECT gm FROM GroupMember gm
            JOIN FETCH gm.user
            WHERE gm.group.id = :groupId
            ORDER BY gm.joinedAt, gm.user.id
            """)
    List<GroupMember> findMembersWithUser(@Param("groupId") Long groupId);

    /** Which of the given users are members of the group. One query instead of one per user. */
    @Query("SELECT gm.user.id FROM GroupMember gm WHERE gm.group.id = :groupId AND gm.user.id IN :userIds")
    List<Long> findMemberIdsAmong(@Param("groupId") Long groupId, @Param("userIds") Collection<Long> userIds);
}
