package org.mysite.ticketing.performance.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 공연 (docs/03_ERD.md - performance) */
@Entity
@Table(name = "performance")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Performance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Genre genre;
    
    @Column(columnDefinition = "TEXT")
    private String description;

    @Column
    private Integer runningTime;

    @Column(length = 20)
    private String ageRating;

    @Column(length = 255)
    private String posterUrl;

    public static Performance create(String title, Genre genre, String description, Integer runningTime,
                                     String ageRating, String posterUrl) {
        Performance performance = new Performance();
        performance.title = title;
        performance.genre = genre;
        performance.description = description;
        performance.runningTime = runningTime;
        performance.ageRating = ageRating;
        performance.posterUrl = posterUrl;

        return performance;
    }
}
