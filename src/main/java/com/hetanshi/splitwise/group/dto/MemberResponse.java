package com.hetanshi.splitwise.group.dto;

import com.hetanshi.splitwise.group.GroupMember;

import java.time.LocalDateTime;

public record MemberResponse(Long userId, String name, String email, LocalDateTime joinedAt) {

    public static MemberResponse from(GroupMember member) {
        return new MemberResponse(
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                member.getJoinedAt());
    }
}
