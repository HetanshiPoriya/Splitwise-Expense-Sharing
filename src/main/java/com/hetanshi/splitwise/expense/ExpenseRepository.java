package com.hetanshi.splitwise.expense;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * All expenses of a group, newest first. The entity graph loads the payer and the
     * splits (with their users) in the same query, instead of one extra query per expense.
     */
    @EntityGraph(attributePaths = {"paidBy", "splits", "splits.user"})
    List<Expense> findByGroupIdOrderByExpenseDateDescIdDesc(Long groupId);
}
