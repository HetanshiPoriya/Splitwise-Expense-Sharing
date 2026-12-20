package com.hetanshi.splitwise.balance;

import com.hetanshi.splitwise.balance.dto.MemberBalance;
import com.hetanshi.splitwise.balance.dto.PaymentResponse;
import com.hetanshi.splitwise.balance.dto.UserSummaryResponse;
import com.hetanshi.splitwise.group.GroupService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BalanceService {

    private final BalanceRepository balanceRepository;
    private final GroupService groupService;
    private final DebtSimplifier debtSimplifier;

    public BalanceService(BalanceRepository balanceRepository, GroupService groupService,
                          DebtSimplifier debtSimplifier) {
        this.balanceRepository = balanceRepository;
        this.groupService = groupService;
        this.debtSimplifier = debtSimplifier;
    }

    @Transactional(readOnly = true)
    public List<MemberBalance> getBalances(Long groupId, Long currentUserId) {
        groupService.getEntity(groupId);   // 404 if the group doesn't exist
        groupService.requireMember(groupId, currentUserId);
        return loadBalances(groupId);
    }

    /** The shortest practical list of payments that would settle the whole group. */
    @Transactional(readOnly = true)
    public List<PaymentResponse> simplify(Long groupId, Long currentUserId) {
        List<MemberBalance> balances = getBalances(groupId, currentUserId);

        Map<Long, BigDecimal> net = new LinkedHashMap<>();
        balances.forEach(b -> net.put(b.userId(), b.net()));
        Map<Long, String> names = balances.stream()
                .collect(Collectors.toMap(MemberBalance::userId, MemberBalance::name));

        return debtSimplifier.simplify(net).stream()
                .map(p -> new PaymentResponse(p.fromUserId(), names.get(p.fromUserId()),
                        p.toUserId(), names.get(p.toUserId()), p.amount()))
                .toList();
    }

    /** Totals across all my groups: what I'm owed, what I owe, and per group. */
    @Transactional(readOnly = true)
    public UserSummaryResponse summary(Long currentUserId) {
        List<UserSummaryResponse.GroupBalance> groups = balanceRepository.findNetBalancesOfUser(currentUserId).stream()
                .map(row -> new UserSummaryResponse.GroupBalance(row.getGroupId(), row.getGroupName(), money(row.getNet())))
                .toList();

        BigDecimal owedToMe = sum(groups.stream().map(UserSummaryResponse.GroupBalance::net)
                .filter(n -> n.signum() > 0).toList());
        BigDecimal iOwe = sum(groups.stream().map(UserSummaryResponse.GroupBalance::net)
                .filter(n -> n.signum() < 0).map(BigDecimal::negate).toList());
        return new UserSummaryResponse(owedToMe, iOwe, owedToMe.subtract(iOwe), groups);
    }

    private List<MemberBalance> loadBalances(Long groupId) {
        return balanceRepository.findNetBalances(groupId).stream()
                .map(row -> new MemberBalance(row.getUserId(), row.getName(), money(row.getNet())))
                .toList();
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
