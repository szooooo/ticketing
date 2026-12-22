package org.mysite.ticketing.venue.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;


/**
 * 구역 (docs/03_ERD.md - section)
 * 지정석(SEATED)은 좌석(Seat)을 가지고, 스탠딩(STANDING)은 등급과 수용인원만 가진다.
 */
@Entity
@Table(name = "section", uniqueConstraints = @UniqueConstraint(columnNames = {"venue_id", "floor", "name"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Section {   // 생성·수정 시각이 필요 없는 기준 데이터라 BaseTimeEntity를 상속하지 않음

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column (nullable = false, length = 10)
    private String floor;

    @Column(nullable = false, length = 20)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private SectionType type;

    @Column
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 5)
    private Grade grade;

    public static Section createSeated(Venue venue, String floor,
                                 String name) {
        Section section = new Section();
        section.venue = venue;
        section.floor = floor;
        section.name = name;
        section.type = SectionType.SEATED;

        return section;
    }

    public static Section createStanding(Venue venue, String floor,
                                 String name, Integer capacity, Grade grade) {
        Section section = new Section();
        section.venue = venue;
        section.floor = floor;
        section.name = name;
        section.type = SectionType.STANDING;
        section.capacity = capacity;
        section.grade = grade;

        return section;
    }
}
