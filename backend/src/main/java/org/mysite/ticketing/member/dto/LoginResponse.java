package org.mysite.ticketing.member.dto;

import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.domain.Role;

public record LoginResponse (String accessToken, MemberInfo member) {
    public record MemberInfo(Long id, String name, Role role) {
        public static MemberInfo from(Member member) {
            return new MemberInfo(member.getId(), member.getName(), member.getRole());
        }
    }
}
