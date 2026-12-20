package com.hetanshi.splitwise.settlement.dto;

import com.hetanshi.splitwise.settlement.Settlement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SettlementResponse(
        Long id,
        Long groupId,
        Long fromUser,
        String fromUserName,
        Long toUser,
        String toUserName,
        BigDecimal amount,
        LocalDateTime createdAt
) {
    public static SettlementResponse from(Settlement s) {
        return new SettlementResponse(
                s.getId(),
                s.getGroup().getId(),
                s.getFromUser().getId(),
                s.getFromUser().getName(),
                s.getToUser().getId(),
                s.getToUser().getName(),
                s.getAmount(),
                s.getCreatedAt());
    }
}
