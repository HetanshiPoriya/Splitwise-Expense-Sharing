package com.hetanshi.splitwise.balance.dto;

import java.math.BigDecimal;

/**
 * A member's net balance in a group.
 * net > 0: others owe them.  net < 0: they owe others.  net = 0: settled.
 */
public record MemberBalance(Long userId, String name, BigDecimal net) {
}
