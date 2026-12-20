package com.hetanshi.splitwise.balance.dto;

import java.math.BigDecimal;

/** A suggested payment, with names so a client can show "Neel pays You ₹1500". */
public record PaymentResponse(
        Long fromUserId,
        String fromUserName,
        Long toUserId,
        String toUserName,
        BigDecimal amount
) {
}
