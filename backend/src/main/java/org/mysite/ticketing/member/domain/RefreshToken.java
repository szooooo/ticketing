package org.mysite.ticketing.member.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.common.BaseTimeEntity;

import java.time.LocalDateTime;

/**
 * 로그인 유지용 Refresh Token (docs/03_ERD.md - refresh_token)
 * 토큰 원문은 저장하지 않고 해시값만 저장한다. DB가 유출돼도 해시로는 로그인할 수 없다.
 * 해시를 만드는 일은 3단계에서 Service가 맡는다. 엔티티는 이미 해시된 값만 받는다.
 */
@Entity
@Getter
@Table(name = "refresh_token")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)              // 한 회원이 여러 기기에서 로그인할 수 있다
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false, unique = true)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    public static RefreshToken create(Member member, String tokenHash, LocalDateTime expiresAt) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.member = member;
        refreshToken.tokenHash = tokenHash;
        refreshToken.expiresAt = expiresAt;
        return refreshToken;
    }

    public boolean isExpired(LocalDateTime now) {
        return !now.isBefore(expiresAt);            // 만료 시각과 같거나 지났으면 만료
    }
}
