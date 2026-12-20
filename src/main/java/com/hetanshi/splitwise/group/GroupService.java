package com.hetanshi.splitwise.group;

import com.hetanshi.splitwise.common.exception.ConflictException;
import com.hetanshi.splitwise.common.exception.ForbiddenException;
import com.hetanshi.splitwise.common.exception.NotFoundException;
import com.hetanshi.splitwise.group.dto.AddMemberRequest;
import com.hetanshi.splitwise.group.dto.CreateGroupRequest;
import com.hetanshi.splitwise.group.dto.GroupResponse;
import com.hetanshi.splitwise.group.dto.MemberResponse;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import com.hetanshi.splitwise.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public GroupService(GroupRepository groupRepository,
                        GroupMemberRepository memberRepository,
                        UserRepository userRepository,
                        UserService userService) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    /** Creates the group and adds the creator as its first member, in one transaction. */
    @Transactional
    public GroupResponse create(CreateGroupRequest request) {
        User creator = userService.getEntity(request.createdBy());
        Group group = groupRepository.save(new Group(request.name().trim(), creator));
        memberRepository.save(new GroupMember(group, creator));
        return toResponse(group);
    }

    @Transactional(readOnly = true)
    public GroupResponse get(Long groupId) {
        return toResponse(getEntity(groupId));
    }

    @Transactional
    public GroupResponse addMember(Long groupId, AddMemberRequest request) {
        Group group = getEntity(groupId);
        String email = UserService.normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NotFoundException("No user with email " + email));
        if (memberRepository.existsByGroupIdAndUserId(groupId, user.getId())) {
            throw new ConflictException(user.getName() + " is already a member of this group");
        }
        memberRepository.save(new GroupMember(group, user));
        return toResponse(group);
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
            throw new ForbiddenException("User " + userId + " is not a member of group " + groupId);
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
