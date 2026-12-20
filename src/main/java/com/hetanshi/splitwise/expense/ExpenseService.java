package com.hetanshi.splitwise.expense;

import com.hetanshi.splitwise.common.PageResponse;
import com.hetanshi.splitwise.common.exception.BadRequestException;
import com.hetanshi.splitwise.common.exception.ConflictException;
import com.hetanshi.splitwise.common.exception.ForbiddenException;
import com.hetanshi.splitwise.common.exception.NotFoundException;
import com.hetanshi.splitwise.expense.dto.CreateExpenseRequest;
import com.hetanshi.splitwise.expense.dto.ExpenseDetails;
import com.hetanshi.splitwise.expense.dto.ExpenseResponse;
import com.hetanshi.splitwise.expense.dto.SplitRequest;
import com.hetanshi.splitwise.expense.dto.UpdateExpenseRequest;
import com.hetanshi.splitwise.expense.split.SplitCalculator;
import com.hetanshi.splitwise.expense.split.SplitInput;
import com.hetanshi.splitwise.expense.split.SplitResult;
import com.hetanshi.splitwise.group.Group;
import com.hetanshi.splitwise.group.GroupMemberRepository;
import com.hetanshi.splitwise.group.GroupService;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    public static final int MAX_PAGE_SIZE = 100;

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

        CalculatedSplit calc = calculate(groupId, request, currentUserId);
        Expense expense = new Expense(
                group,
                calc.users().get(request.paidBy()),
                calc.users().get(currentUserId),
                request.description().trim(),
                request.amount(),
                request.splitType(),
                request.expenseDate());
        calc.shares().forEach(share -> expense.addSplit(calc.users().get(share.userId()), share.amount()));

        Expense saved = expenseRepository.saveAndFlush(expense);   // cascade saves the splits too
        return ExpenseResponse.from(saved);
    }

    /**
     * Replaces the details and splits of an expense. Only whoever created it or paid it may edit it.
     *
     * Two layers of protection against lost updates:
     * 1. The client sends the version it last saw. If it's older than the current one,
     *    someone else edited the expense in between: 409, "please refresh".
     * 2. @Version on the entity: if two edits run at exactly the same moment, both pass
     *    step 1, but only one UPDATE matches the old version; the other fails with 409.
     */
    @Transactional
    public ExpenseResponse updateExpense(Long expenseId, UpdateExpenseRequest request, Long currentUserId) {
        Expense expense = getForChange(expenseId, currentUserId);
        if (!expense.getVersion().equals(request.version())) {
            throw new ConflictException("Expense was modified by someone else, please refresh");
        }

        Long groupId = expense.getGroup().getId();
        CalculatedSplit calc = calculate(groupId, request, currentUserId);

        expense.update(calc.users().get(request.paidBy()), request.description().trim(), request.amount(),
                request.splitType(), request.expenseDate());

        // Delete the old splits first: the same person may be in the new split, and
        // (expense_id, user_id) is unique, so the old row has to be gone before the new insert.
        expense.clearSplits();
        expenseRepository.flush();
        calc.shares().forEach(share -> expense.addSplit(calc.users().get(share.userId()), share.amount()));
        expenseRepository.flush();   // so the response shows the new version number

        return ExpenseResponse.from(expense);
    }

    @Transactional
    public void deleteExpense(Long expenseId, Long currentUserId) {
        Expense expense = getForChange(expenseId, currentUserId);
        expenseRepository.delete(expense);   // splits are deleted with it (cascade)
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(Long expenseId, Long currentUserId) {
        Expense expense = expenseRepository.findWithDetailsById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense " + expenseId + " not found"));
        groupService.requireMember(expense.getGroup().getId(), currentUserId);
        return ExpenseResponse.from(expense);
    }

    /** One page of a group's expenses, newest first. */
    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> listForGroup(Long groupId, int page, int size, Long currentUserId) {
        if (page < 0) {
            throw new BadRequestException("page must be 0 or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        groupService.getEntity(groupId);   // 404 if the group doesn't exist
        groupService.requireMember(groupId, currentUserId);

        Page<Long> ids = expenseRepository.findIdPageByGroupId(groupId, PageRequest.of(page, size));
        List<Long> order = ids.getContent();
        List<ExpenseResponse> content = expenseRepository.findWithDetailsByIdIn(order).stream()
                .sorted(Comparator.comparingInt(e -> order.indexOf(e.getId())))   // keep the page's order
                .map(ExpenseResponse::from)
                .toList();
        return new PageResponse<>(content, page, size, ids.getTotalElements(), ids.getTotalPages());
    }

    /** Loads an expense the current user is allowed to change: they created it or paid it. */
    private Expense getForChange(Long expenseId, Long currentUserId) {
        Expense expense = expenseRepository.findWithDetailsById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense " + expenseId + " not found"));
        groupService.requireMember(expense.getGroup().getId(), currentUserId);
        boolean allowed = Objects.equals(expense.getCreatedBy().getId(), currentUserId)
                || Objects.equals(expense.getPaidBy().getId(), currentUserId);
        if (!allowed) {
            throw new ForbiddenException("Only the person who added or paid this expense can change it");
        }
        return expense;
    }

    /** The calculated shares plus every user involved, loaded with one query. */
    private record CalculatedSplit(List<SplitResult> shares, Map<Long, User> users) {
    }

    private CalculatedSplit calculate(Long groupId, ExpenseDetails details, Long currentUserId) {
        List<Long> splitUserIds = details.splits().stream().map(SplitRequest::userId).toList();
        requireAllMembers(groupId, details.paidBy(), splitUserIds);

        List<SplitInput> inputs = details.splits().stream()
                .map(s -> new SplitInput(s.userId(), s.value()))
                .toList();
        List<SplitResult> shares = splitCalculator.calculate(details.splitType(), details.amount(), inputs);

        Set<Long> userIds = new HashSet<>(splitUserIds);
        userIds.add(details.paidBy());
        userIds.add(currentUserId);
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return new CalculatedSplit(shares, users);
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
