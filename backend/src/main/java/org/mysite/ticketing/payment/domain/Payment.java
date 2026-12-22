package org.mysite.ticketing.payment.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.booking.domain.Booking;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;

import java.time.LocalDateTime;

/** 결제 (docs/03_ERD.md - payment). 예매와 1:1, 결제 즉시 DONE */
@Entity
@Getter
@Table(name = "payment",uniqueConstraints = @UniqueConstraint(columnNames = {"booking_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10, nullable = false)
    private PaymentMethod method;

    @Column(nullable = false)
    private int amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10, nullable = false)
    private PaymentStatus status;

    @Column(nullable = false)
    private LocalDateTime paidAt;

    @Column
    private LocalDateTime refundedAt;

    public static Payment create(Booking booking, PaymentMethod method, int amount,
                                 LocalDateTime now) {
        Payment payment = new Payment();
        payment.booking = booking;
        payment.method = method;
        payment.amount = amount;
        payment.status = PaymentStatus.DONE;
        payment.paidAt = now;

        return payment;
    }

    public void refund(LocalDateTime now) {
        if(this.status != PaymentStatus.DONE) {
            throw new BusinessException(ErrorCode.INVALID_BOOKING_STATUS);
        }
        this.status = PaymentStatus.REFUNDED;
        this.refundedAt = now;
    }
}
