package com.hetanshi.splitwise.group;

import com.hetanshi.splitwise.balance.BalanceRepository;
import com.hetanshi.splitwise.common.exception.BadRequestException;
import com.hetanshi.splitwise.common.exception.ConflictException;
import com.hetanshi.splitwise.common.exception.ForbiddenException;
import com.hetanshi.splitwise.common.exception.NotFoundException;
import com.hetanshi.splitwise.group.dto.AddMemberRequest;
import com.hetanshi.splitwise.group.dto.CreateGroupRequest;
import com.hetanshi.splitwise.group.dto.GroupResponse;
import com.hetanshi.splitwise.group.dto.GroupSummaryResponse;
import com.hetanshi.splitwise.group.dto.MemberResponse;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import com.hetanshi.splitwise.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final BalanceRepository balanceRepository;

    public GroupService(GroupRepository groupRepository,
                        GroupMemberRepository memberRepository,
                        UserRepository userRepository,
                        UserService userService,
                        BalanceRepository balanceRepository) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.balanceRepository = balanceRepository;
    }

    /** Creates the group and adds the creator as its first member, in one transaction. */
    @Transactional
    public GroupResponse create(CreateGroupRequest request, Long currentUserId) {
        User creator = userService.getEntity(currentUserId);
        Group group = groupRepository.save(new Group(request.name().trim(), creator));
        memberRepository.save(new GroupMember(group, creator));
        return toResponse(group);
    }

    @Transactional(readOnly = true)
    public List<GroupSummaryResponse> myGroups(Long currentUserId) {
        return memberRepository.findGroupsOfUser(currentUserId);
    }

    @Transactional(readOnly = true)
    public GroupResponse get(Long groupId, Long currentUserId) {
        Group group = getEntity(groupId);
        requireMember(groupId, currentUserId);
        return toResponse(group);
    }

    /** Any member can add a friend to the group by their email. */
    @Transactional
    public GroupResponse addMember(Long groupId, AddMemberRequest request, Long currentUserId) {
        Group group = getEntity(groupId);
        requireMember(groupId, currentUserId);

        String email = UserService.normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NotFoundException("No user with email " + email));
        if (memberRepository.existsByGroupIdAndUserId(groupId, user.getId())) {
            throw new ConflictException(user.getName() + " is already a member of this group");
        }
        memberRepository.save(new GroupMember(group, user));
        return toResponse(group);
    }

    /**
     * Removes a member. Rules:
     * - you can remove yourself (leave), and the group's creator can remove anyone
     * - the creator can't be removed
     * - only someone whose balance in the group is exactly 0 can be removed,
     *   otherwise money owed to or by them would disappear
     */
    @Transactional
    public void removeMember(Long groupId, Long memberUserId, Long currentUserId) {
        Group group = getEntity(groupId);
        requireMember(groupId, currentUserId);

        Long creatorId = group.getCreatedBy().getId();
        boolean leaving = Objects.equals(memberUserId, currentUserId);
        if (!leaving && !Objects.equals(currentUserId, creatorId)) {
            throw new ForbiddenException("Only the group's creator can remove other members");
        }
        if (Objects.equals(memberUserId, creatorId)) {
            throw new BadRequestException("The group's creator can't be removed");
        }
        GroupMember member = memberRepository.findById(new GroupMemberId(groupId, memberUserId))
                .orElseThrow(() -> new NotFoundException("User " + memberUserId + " is not a member of this group"));

        BigDecimal balance = balanceRepository.findNetBalances(groupId).stream()
                .filter(row -> row.getUserId().equals(memberUserId))
                .map(BalanceRepository.NetBalanceRow::getNet)
                .findFirst()
                .orElse(BigDecimal.ZERO);
        if (balance.signum() != 0) {
            throw new ConflictException(member.getUser().getName() + " can't be removed: their balance is "
                    + balance.toPlainString() + ", it must be settled to 0 first");
        }
        memberRepository.delete(member);
    }

    @Transactional(readOnly = true)
    public Group getEntity(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new NotFoundException("Group " + groupId + " not found"));
    }

    /** Every action inside a group is only allowed for its members. */
    @Transactional(readOnly = true)
    public void requireMember(Long groupId, Long userId) {
        if (!memberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ForbiddenException("You are not a member of this group");
        }
    }

    private GroupResponse toResponse(Group group) {
        List<MemberResponse> members = memberRepository.findMembersWithUser(group.getId()).stream()
                .map(MemberResponse::from)
                .toList();
        return new GroupResponse(group.getId(), group.getName(), group.getCreatedBy().getId(),
                group.getCreatedAt(), members);
    }
}
