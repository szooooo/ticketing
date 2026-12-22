package org.mysite.ticketing.venue.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 공연장 (docs/03_ERD.md - venue)
 * 구역(Section)이 이 공연장을 참조한다. 공연장 쪽에서는 구역 목록을 들고 있지 않는다 (단방향 연관관계).
 */
@Entity
@Table(name = "venue")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Venue {   // 생성·수정 시각이 필요 없는 기준 데이터라 BaseTimeEntity를 상속하지 않음

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 100)
    private String address;

    public static Venue create(String name, String address) {
        Venue venue = new Venue();
        venue.name = name;
        venue.address = address;
        return venue;
    }
}
