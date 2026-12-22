package org.mysite.ticketing.venue.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "seat", uniqueConstraints = @UniqueConstraint(columnNames = {"section_id","row_no","seat_no"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @Column(nullable = false)
    private int rowNo;

    @Column(nullable = false)
    private int seatNo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 5)
    private Grade grade;

    @Column(name = "pos_x", nullable = false)   // 이름을 안 정하면 posx가 된다 (끝 글자 대문자는 _로 안 바뀜)
    private int posX;

    @Column(name = "pos_y", nullable = false)
    private int posY;

    public static Seat create(Section section, int rowNo, int seatNo, Grade grade, int posX, int posY) {
        Seat seat = new Seat();
        seat.section = section;
        seat.rowNo = rowNo;
        seat.seatNo = seatNo;
        seat.grade = grade;
        seat.posX = posX;
        seat.posY = posY;

        return seat;
    }
}
