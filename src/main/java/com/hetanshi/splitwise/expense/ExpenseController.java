package com.hetanshi.splitwise.expense;

import com.hetanshi.splitwise.expense.dto.CreateExpenseRequest;
import com.hetanshi.splitwise.expense.dto.ExpenseResponse;
import com.hetanshi.splitwise.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse add(@PathVariable Long groupId,
                               @Valid @RequestBody CreateExpenseRequest request,
                               @AuthenticationPrincipal CurrentUser me) {
        return expenseService.addExpense(groupId, request, me.id());
    }

    @GetMapping
    public List<ExpenseResponse> list(@PathVariable Long groupId, @AuthenticationPrincipal CurrentUser me) {
        return expenseService.listForGroup(groupId, me.id());
    }
}
