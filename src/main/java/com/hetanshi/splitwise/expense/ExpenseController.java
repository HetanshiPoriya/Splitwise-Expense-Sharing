package com.hetanshi.splitwise.expense;

import com.hetanshi.splitwise.common.PageResponse;
import com.hetanshi.splitwise.expense.dto.CreateExpenseRequest;
import com.hetanshi.splitwise.expense.dto.ExpenseResponse;
import com.hetanshi.splitwise.expense.dto.UpdateExpenseRequest;
import com.hetanshi.splitwise.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping("/api/groups/{groupId}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse add(@PathVariable Long groupId,
                               @Valid @RequestBody CreateExpenseRequest request,
                               @AuthenticationPrincipal CurrentUser me) {
        return expenseService.addExpense(groupId, request, me.id());
    }

    @GetMapping("/api/groups/{groupId}/expenses")
    public PageResponse<ExpenseResponse> list(@PathVariable Long groupId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size,
                                              @AuthenticationPrincipal CurrentUser me) {
        return expenseService.listForGroup(groupId, page, size, me.id());
    }

    @GetMapping("/api/expenses/{expenseId}")
    public ExpenseResponse get(@PathVariable Long expenseId, @AuthenticationPrincipal CurrentUser me) {
        return expenseService.get(expenseId, me.id());
    }

    @PutMapping("/api/expenses/{expenseId}")
    public ExpenseResponse update(@PathVariable Long expenseId,
                                  @Valid @RequestBody UpdateExpenseRequest request,
                                  @AuthenticationPrincipal CurrentUser me) {
        return expenseService.updateExpense(expenseId, request, me.id());
    }

    @DeleteMapping("/api/expenses/{expenseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long expenseId, @AuthenticationPrincipal CurrentUser me) {
        expenseService.deleteExpense(expenseId, me.id());
    }
}
