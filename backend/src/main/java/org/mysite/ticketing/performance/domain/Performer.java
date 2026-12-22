package org.mysite.ticketing.performance.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 출연자 (docs/03_ERD.md - performer) */
@Entity
@Getter
@Table(name = "performer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Performer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_id", nullable = false)
    private Performance performance;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column (nullable = false, length = 10)
    private PerformerRole role;

    public static Performer create(Performance performance,
                             String name,
                             PerformerRole role) {
        Performer performer = new Performer();
        performer.performance = performance;
        performer.name = name;
        performer.role = role;

        return performer;
    }
}
