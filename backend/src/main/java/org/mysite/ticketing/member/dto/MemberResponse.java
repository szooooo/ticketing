package org.mysite.ticketing.member.dto;

import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.domain.Role;

public record MemberResponse (
        Long id, String email, String name, String phone, Role role
){ public static MemberResponse from(Member member){
    return new MemberResponse(
            member.getId(),
            member.getEmail(),
            member.getName(),
            member.getPhone(),
            member.getRole());
    }
}
