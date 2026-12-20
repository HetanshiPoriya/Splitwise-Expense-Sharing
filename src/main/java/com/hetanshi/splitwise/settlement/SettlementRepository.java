package com.hetanshi.splitwise.settlement;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    /** Payment history of a group, newest first, with both users loaded in the same query. */
    @EntityGraph(attributePaths = {"fromUser", "toUser"})
    List<Settlement> findByGroupIdOrderByCreatedAtDescIdDesc(Long groupId);
}
