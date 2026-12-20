package com.hetanshi.splitwise.settlement;

import com.hetanshi.splitwise.balance.BalanceRepository;
import com.hetanshi.splitwise.common.exception.BadRequestException;
import com.hetanshi.splitwise.common.exception.ForbiddenException;
import com.hetanshi.splitwise.group.Group;
import com.hetanshi.splitwise.group.GroupRepository;
import com.hetanshi.splitwise.group.GroupService;
import com.hetanshi.splitwise.settlement.dto.CreateSettlementRequest;
import com.hetanshi.splitwise.settlement.dto.SettlementResponse;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final GroupRepository groupRepository;
    private final GroupService groupService;
    private final UserRepository userRepository;
    private final BalanceRepository balanceRepository;

    public SettlementService(SettlementRepository settlementRepository,
                             GroupRepository groupRepository,
                             GroupService groupService,
                             UserRepository userRepository,
                             BalanceRepository balanceRepository) {
        this.settlementRepository = settlementRepository;
        this.groupRepository = groupRepository;
        this.groupService = groupService;
        this.userRepository = userRepository;
        this.balanceRepository = balanceRepository;
    }

    /**
     * Records "fromUser paid toUser amount". Rules:
     * - you can only record a payment you made or received
     * - both people must be members, and they must be different people
     * - the payer must actually owe at least that much, and the receiver must be owed
     *   at least that much (no overpaying, which would flip who owes whom)
     */
    @Transactional
    public SettlementResponse record(Long groupId, CreateSettlementRequest request, Long currentUserId) {
        groupService.getEntity(groupId);   // 404 if the group doesn't exist
        groupService.requireMember(groupId, currentUserId);

        if (Objects.equals(request.fromUser(), request.toUser())) {
            throw new BadRequestException("You can't pay yourself");
        }
        if (!currentUserId.equals(request.fromUser()) && !currentUserId.equals(request.toUser())) {
            throw new ForbiddenException("You can only record a payment you made or received");
        }

        // Lock the group row until this transaction ends, so two payments recorded at the
        // same moment can't both pass the "not more than owed" check below.
        Group group = groupRepository.findByIdForUpdate(groupId).orElseThrow();

        Map<Long, BigDecimal> net = balanceRepository.findNetBalances(groupId).stream()
                .collect(Collectors.toMap(BalanceRepository.NetBalanceRow::getUserId,
                        BalanceRepository.NetBalanceRow::getNet));
        if (!net.containsKey(request.fromUser()) || !net.containsKey(request.toUser())) {
            throw new BadRequestException("Both people must be members of this group");
        }

        BigDecimal payerOwes = net.get(request.fromUser()).negate();     // > 0 if they owe
        BigDecimal receiverIsOwed = net.get(request.toUser());           // > 0 if they're owed
        if (payerOwes.signum() <= 0) {
            throw new BadRequestException("User " + request.fromUser() + " doesn't owe anything in this group");
        }
        if (receiverIsOwed.signum() <= 0) {
            throw new BadRequestException("User " + request.toUser() + " isn't owed anything in this group");
        }
        BigDecimal max = payerOwes.min(receiverIsOwed);
        if (request.amount().compareTo(max) > 0) {
            throw new BadRequestException("Amount is more than is owed: at most " + max.toPlainString() + " can be paid");
        }

        Map<Long, User> users = userRepository
                .findAllById(List.of(request.fromUser(), request.toUser(), currentUserId)).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Settlement settlement = settlementRepository.save(new Settlement(
                group,
                users.get(request.fromUser()),
                users.get(request.toUser()),
                request.amount(),
                users.get(currentUserId)));
        return SettlementResponse.from(settlement);
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> history(Long groupId, Long currentUserId) {
        groupService.getEntity(groupId);
        groupService.requireMember(groupId, currentUserId);
        return settlementRepository.findByGroupIdOrderByCreatedAtDescIdDesc(groupId).stream()
                .map(SettlementResponse::from)
                .toList();
    }
}
