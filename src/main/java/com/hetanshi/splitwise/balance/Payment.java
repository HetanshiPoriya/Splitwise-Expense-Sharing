package com.hetanshi.splitwise.balance;

import java.math.BigDecimal;

/** One suggested payment: fromUserId should pay toUserId this amount. */
public record Payment(Long fromUserId, Long toUserId, BigDecimal amount) {
}
