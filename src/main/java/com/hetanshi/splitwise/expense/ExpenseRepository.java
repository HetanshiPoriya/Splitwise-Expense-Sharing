package com.hetanshi.splitwise.expense;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * Pagination in two steps.
     * Step 1: one page of expense ids (LIMIT/OFFSET in SQL) plus the total count.
     *
     * Why not fetch the splits in the same query? Joining a collection multiplies the rows,
     * so the database can't apply LIMIT correctly; Hibernate would load ALL rows and page in memory.
     */
    @Query(value = """
            SELECT e.id FROM Expense e
            WHERE e.group.id = :groupId
            ORDER BY e.expenseDate DESC, e.id DESC
            """,
            countQuery = "SELECT COUNT(e) FROM Expense e WHERE e.group.id = :groupId")
    Page<Long> findIdPageByGroupId(@Param("groupId") Long groupId, Pageable pageable);

    /** Step 2: load those expenses with payer, splits and split users in one query. */
    @EntityGraph(attributePaths = {"group", "paidBy", "createdBy", "splits", "splits.user"})
    List<Expense> findWithDetailsByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = {"group", "paidBy", "createdBy", "splits", "splits.user"})
    Optional<Expense> findWithDetailsById(Long id);
}
