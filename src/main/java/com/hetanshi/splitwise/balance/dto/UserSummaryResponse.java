package com.hetanshi.splitwise.balance.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * My position across all my groups.
 * totalOwedToMe: sum of my positive group balances; totalIOwe: sum of my negative ones (as a positive number).
 */
public record UserSummaryResponse(
        BigDecimal totalOwedToMe,
        BigDecimal totalIOwe,
        BigDecimal net,
        List<GroupBalance> groups
) {
    public record GroupBalance(Long groupId, String groupName, BigDecimal net) {
    }
}
