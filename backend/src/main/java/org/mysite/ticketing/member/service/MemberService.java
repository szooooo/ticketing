package org.mysite.ticketing.member.service;


import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.dto.MemberResponse;
import org.mysite.ticketing.member.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {
    private final MemberRepository memberRepository;

    public MemberResponse getMe(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .filter(m -> !m.isWithdrawn())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));

        return MemberResponse.from(member);
    }
}
