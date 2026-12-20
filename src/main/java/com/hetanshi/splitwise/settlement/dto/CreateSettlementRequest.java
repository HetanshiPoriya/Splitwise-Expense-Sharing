package com.hetanshi.splitwise.settlement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** "fromUser paid toUser this amount". */
public record CreateSettlementRequest(
        @NotNull Long fromUser,
        @NotNull Long toUser,

        @NotNull
        @DecimalMin(value = "0.01", message = "must be at least 0.01")
        @Digits(integer = 10, fraction = 2, message = "must have at most 2 decimal places")
        BigDecimal amount
) {
}
