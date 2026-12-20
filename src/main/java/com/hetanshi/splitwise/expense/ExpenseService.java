package com.hetanshi.splitwise.expense;

import com.hetanshi.splitwise.common.exception.BadRequestException;
import com.hetanshi.splitwise.expense.dto.CreateExpenseRequest;
import com.hetanshi.splitwise.expense.dto.ExpenseResponse;
import com.hetanshi.splitwise.expense.dto.SplitRequest;
import com.hetanshi.splitwise.expense.split.SplitCalculator;
import com.hetanshi.splitwise.expense.split.SplitInput;
import com.hetanshi.splitwise.expense.split.SplitResult;
import com.hetanshi.splitwise.group.Group;
import com.hetanshi.splitwise.group.GroupMemberRepository;
import com.hetanshi.splitwise.group.GroupService;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final GroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final SplitCalculator splitCalculator;

    public ExpenseService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          GroupMemberRepository memberRepository,
                          UserRepository userRepository,
                          SplitCalculator splitCalculator) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.splitCalculator = splitCalculator;
    }

    /**
     * Saves the expense and all its splits in ONE transaction:
     * either everything is saved, or (if anything fails) nothing is.
     */
    @Transactional
    public ExpenseResponse addExpense(Long groupId, CreateExpenseRequest request, Long currentUserId) {
        Group group = groupService.getEntity(groupId);
        groupService.requireMember(groupId, currentUserId);

        List<Long> splitUserIds = request.splits().stream().map(SplitRequest::userId).toList();
        requireAllMembers(groupId, request.paidBy(), splitUserIds);

        List<SplitInput> inputs = request.splits().stream()
                .map(s -> new SplitInput(s.userId(), s.value()))
                .toList();
        List<SplitResult> shares = splitCalculator.calculate(request.splitType(), request.amount(), inputs);

        // Load every user involved with one query.
        Set<Long> userIds = new HashSet<>(splitUserIds);
        userIds.add(request.paidBy());
        userIds.add(currentUserId);
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Expense expense = new Expense(
                group,
                users.get(request.paidBy()),
                users.get(currentUserId),
                request.description().trim(),
                request.amount(),
                request.splitType(),
                request.expenseDate());
        shares.forEach(share -> expense.addSplit(users.get(share.userId()), share.amount()));

        return ExpenseResponse.from(expenseRepository.save(expense));   // cascade saves the splits too
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listForGroup(Long groupId, Long currentUserId) {
        groupService.getEntity(groupId);   // 404 if the group doesn't exist
        groupService.requireMember(groupId, currentUserId);
        return expenseRepository.findByGroupIdOrderByExpenseDateDescIdDesc(groupId).stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    /** The payer and everyone in the split must belong to the group. */
    private void requireAllMembers(Long groupId, Long paidBy, List<Long> splitUserIds) {
        Set<Long> needed = new LinkedHashSet<>(splitUserIds);
        needed.add(paidBy);
        Set<Long> members = new HashSet<>(memberRepository.findMemberIdsAmong(groupId, needed));
        needed.removeAll(members);
        if (!needed.isEmpty()) {
            throw new BadRequestException("Not members of this group: " + needed);
        }
    }
}
