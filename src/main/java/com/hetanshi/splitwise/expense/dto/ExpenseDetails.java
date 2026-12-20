package com.hetanshi.splitwise.expense.dto;

import com.hetanshi.splitwise.expense.SplitType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** What creating and editing an expense have in common, so the service can handle both the same way. */
public interface ExpenseDetails {

    String description();

    BigDecimal amount();

    Long paidBy();

    SplitType splitType();

    LocalDate expenseDate();

    List<SplitRequest> splits();
}
