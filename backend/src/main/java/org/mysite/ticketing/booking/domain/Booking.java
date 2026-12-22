package org.mysite.ticketing.booking.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.common.BaseTimeEntity;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.performance.domain.Showtime;

import java.time.LocalDateTime;

/** 예매 (docs/03_ERD.md - booking). 새 예매는 항상 PENDING, 결제 마감은 생성 시각 + 5분 */
@Entity
@Getter
@Table(name="booking")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "showtime_id")
    private Showtime showtime;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private BookingStatus status;

    @Column(nullable = false)
    private int totalPrice;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column
    private LocalDateTime canceledAt;

    public static Booking create(Member member, Showtime showtime,
                                 int totalPrice,
                                 LocalDateTime now) {
        Booking booking = new Booking();

        booking.member = member;
        booking.showtime = showtime;
        booking.totalPrice = totalPrice;
        booking.status = BookingStatus.PENDING;
        booking.expiresAt = now.plusMinutes(5);


        return booking;


    }


}
