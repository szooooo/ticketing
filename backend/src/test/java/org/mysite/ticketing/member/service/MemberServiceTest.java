package org.mysite.ticketing.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.domain.Role;
import org.mysite.ticketing.member.dto.MemberResponse;
import org.mysite.ticketing.member.repository.MemberRepository;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    MemberRepository memberRepository;

    @InjectMocks
    MemberService memberService;

    private Member member() {
        Member member = Member.create("user@test.com", "$2a$10$hash", "홍길동", "010-1234-5678");
        ReflectionTestUtils.setField(member, "id", 7L);
        return member;
    }

    @Test
    @DisplayName("내 정보: id·이메일·이름·전화·권한을 돌려주고, 비밀번호는 응답에 없다")
    void getMe() {
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member()));

        MemberResponse me = memberService.getMe(7L);

        assertThat(me).isEqualTo(new MemberResponse(7L, "user@test.com", "홍길동", "010-1234-5678", Role.USER));
        assertThat(MemberResponse.class.getRecordComponents())
                .extracting("name")
                .doesNotContain("password");
    }

    @Test
    @DisplayName("토큰은 유효한데 회원이 없으면 INVALID_TOKEN")
    void notFound() {
        when(memberRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> memberService.getMe(7L))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("탈퇴한 회원이면(토큰 30분이 아직 남았어도) INVALID_TOKEN")
    void withdrawn() {
        Member member = member();
        member.withdraw();
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> memberService.getMe(7L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TOKEN);
    }
}
