package org.mysite.ticketing.global.common;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 목록 API의 페이지 응답 형식 (docs/05_API명세.md 2-4).
 * Spring의 Page를 그대로 내보내면 필요 없는 필드가 많고 형식이 바뀔 수 있어서 직접 정의한다.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
