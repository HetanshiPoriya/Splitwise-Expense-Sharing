package com.hetanshi.splitwise.balance;

import com.hetanshi.splitwise.balance.dto.MemberBalance;
import com.hetanshi.splitwise.balance.dto.PaymentResponse;
import com.hetanshi.splitwise.balance.dto.UserSummaryResponse;
import com.hetanshi.splitwise.security.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public List<MemberBalance> balances(@PathVariable Long groupId, @AuthenticationPrincipal CurrentUser me) {
        return balanceService.getBalances(groupId, me.id());
    }

    @GetMapping("/api/groups/{groupId}/simplify")
    public List<PaymentResponse> simplify(@PathVariable Long groupId, @AuthenticationPrincipal CurrentUser me) {
        return balanceService.simplify(groupId, me.id());
    }

    @GetMapping("/api/users/me/summary")
    public UserSummaryResponse mySummary(@AuthenticationPrincipal CurrentUser me) {
        return balanceService.summary(me.id());
    }
}
