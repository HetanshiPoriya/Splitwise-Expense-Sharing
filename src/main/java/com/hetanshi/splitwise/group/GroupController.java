package com.hetanshi.splitwise.group;

import com.hetanshi.splitwise.group.dto.AddMemberRequest;
import com.hetanshi.splitwise.group.dto.CreateGroupRequest;
import com.hetanshi.splitwise.group.dto.GroupResponse;
import com.hetanshi.splitwise.group.dto.GroupSummaryResponse;
import com.hetanshi.splitwise.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@Valid @RequestBody CreateGroupRequest request,
                                @AuthenticationPrincipal CurrentUser me) {
        return groupService.create(request, me.id());
    }

    @GetMapping
    public List<GroupSummaryResponse> myGroups(@AuthenticationPrincipal CurrentUser me) {
        return groupService.myGroups(me.id());
    }

    @GetMapping("/{groupId}")
    public GroupResponse get(@PathVariable Long groupId, @AuthenticationPrincipal CurrentUser me) {
        return groupService.get(groupId, me.id());
    }

    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse addMember(@PathVariable Long groupId,
                                   @Valid @RequestBody AddMemberRequest request,
                                   @AuthenticationPrincipal CurrentUser me) {
        return groupService.addMember(groupId, request, me.id());
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable Long groupId, @PathVariable Long userId,
                             @AuthenticationPrincipal CurrentUser me) {
        groupService.removeMember(groupId, userId, me.id());
    }
}
