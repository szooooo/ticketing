package org.mysite.ticketing.member.domain;

/** 회원 권한 */
public enum Role {
    USER,   // 일반 회원: 예매, 리뷰
    ADMIN   // 관리자: 매출 조회, (추가 단계) 공연 등록
}
