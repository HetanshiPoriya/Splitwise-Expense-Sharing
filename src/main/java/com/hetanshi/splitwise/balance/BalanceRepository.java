package com.hetanshi.splitwise.balance;

import com.hetanshi.splitwise.expense.Expense;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * Balances are calculated from expenses and splits every time they're asked for,
 * never stored. That way editing or deleting an expense can't leave them out of date.
 */
public interface BalanceRepository extends Repository<Expense, Long> {

    /** One row per member. Column aliases are quoted so Postgres keeps their camelCase. */
    interface NetBalanceRow {
        Long getUserId();

        String getName();

        BigDecimal getNet();
    }

    /**
     * net = (what they paid for the group) - (their shares of the group's expenses),
     * computed in one query with GROUP BY, instead of loading every expense into Java.
     */
    @Query(nativeQuery = true, value = """
            SELECT u.id   AS "userId",
                   u.name AS "name",
                   COALESCE(paid.total, 0) - COALESCE(owed.total, 0) AS "net"
            FROM group_members gm
            JOIN users u ON u.id = gm.user_id
            LEFT JOIN (SELECT e.paid_by AS uid, SUM(e.amount) AS total
                       FROM expenses e
                       WHERE e.group_id = :groupId
                       GROUP BY e.paid_by) paid ON paid.uid = u.id
            LEFT JOIN (SELECT es.user_id AS uid, SUM(es.amount_owed) AS total
                       FROM expense_splits es
                       JOIN expenses e ON e.id = es.expense_id
                       WHERE e.group_id = :groupId
                       GROUP BY es.user_id) owed ON owed.uid = u.id
            WHERE gm.group_id = :groupId
            ORDER BY gm.joined_at, u.id
            """)
    List<NetBalanceRow> findNetBalances(@Param("groupId") Long groupId);
}
