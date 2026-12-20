package com.hetanshi.splitwise.balance;

import com.hetanshi.splitwise.balance.dto.MemberBalance;
import com.hetanshi.splitwise.group.GroupService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;

@Service
public class BalanceService {

    private final BalanceRepository balanceRepository;
    private final GroupService groupService;

    public BalanceService(BalanceRepository balanceRepository, GroupService groupService) {
        this.balanceRepository = balanceRepository;
        this.groupService = groupService;
    }

    @Transactional(readOnly = true)
    public List<MemberBalance> getBalances(Long groupId, Long currentUserId) {
        groupService.getEntity(groupId);   // 404 if the group doesn't exist
        groupService.requireMember(groupId, currentUserId);
        return balanceRepository.findNetBalances(groupId).stream()
                .map(row -> new MemberBalance(row.getUserId(), row.getName(),
                        row.getNet().setScale(2, RoundingMode.UNNECESSARY)))
                .toList();
    }
}
