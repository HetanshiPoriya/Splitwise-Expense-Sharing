package com.hetanshi.splitwise.balance;

import com.hetanshi.splitwise.balance.dto.MemberBalance;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    @GetMapping("/api/groups/{groupId}/balances")
    public List<MemberBalance> balances(@PathVariable Long groupId) {
        return balanceService.getBalances(groupId);
    }
}
