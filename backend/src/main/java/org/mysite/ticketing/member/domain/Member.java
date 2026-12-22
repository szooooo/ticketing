package org.mysite.ticketing.member.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.common.BaseTimeEntity;

/**
 * 회원 (docs/03_ERD.md - member)
 */
@Entity                                             // ① 이 클래스는 DB 테이블과 연결된다
@Table(name = "member")                             // ② 연결할 테이블 이름
@Getter                                             // ③ getter만 만든다 (setter는 만들지 않는다)
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // ④ JPA용 기본 생성자 (외부에서 new Member() 금지)
public class Member extends BaseTimeEntity {        // ⑤ created_at, updated_at 자동 기록

    @Id                                                  // ⑥ 기본키
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // ⑦ MySQL AUTO_INCREMENT로 번호 자동 생성
    private Long id;

    @Column(nullable = false, unique = true, length = 100)  // ⑧ NOT NULL, UNIQUE, VARCHAR(100)
    private String email;

    @Column(nullable = false)    // BCrypt로 암호화된 값이 들어간다 (원래 비밀번호 X)
    private String password;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(length = 20)         // nullable 생략 = NULL 허용
    private String phone;

    @Enumerated(EnumType.STRING)  // ⑨ enum을 "USER" 같은 문자열로 저장 (기본값은 숫자 0, 1)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Role role;

    private LocalDateTime deletedAt;  // 탈퇴 시각. NULL이면 활성 회원 (소프트 삭제, 규칙 M3)

    // ⑩ 객체를 만드는 방법은 이 정적 메서드 하나로 제한한다 → 필수 값이 빠진 회원이 만들어질 수 없다
    public static Member create(String email, String encodedPassword, String name, String phone) {
        Member member = new Member();
        member.email = email;
        member.password = encodedPassword;
        member.name = name;
        member.phone = phone;
        member.role = Role.USER;      // 가입하면 항상 일반 회원
        return member;
    }

    // ⑪ 상태 변경은 setter 대신 "의미 있는 이름"의 메서드로
    public void withdraw() {
        this.deletedAt = LocalDateTime.now();
    }

    public boolean isWithdrawn() {
        return deletedAt != null;
    }
}
