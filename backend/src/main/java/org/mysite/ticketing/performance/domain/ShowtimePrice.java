package org.mysite.ticketing.performance.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.venue.domain.Grade;

/** 회차별 등급 가격 (docs/03_ERD.md - showtime_price) */
@Entity
@Getter
@Table(name = "showtime_price",
        uniqueConstraints=@UniqueConstraint(columnNames={"showtime_id","grade"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShowtimePrice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "showtime_id")
    private Showtime showtime;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 5, nullable = false)
    private Grade grade;

    @Column(nullable = false)
    private int price;

    public static ShowtimePrice create(Showtime showtime,
                                       Grade grade,
                                       int price) {
        ShowtimePrice showtimePrice = new ShowtimePrice();
        showtimePrice.showtime = showtime;
        showtimePrice.grade = grade;
        showtimePrice.price = price;

        return showtimePrice;
    }
}
