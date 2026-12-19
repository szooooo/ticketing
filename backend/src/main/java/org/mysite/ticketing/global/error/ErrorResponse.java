package org.mysite.ticketing.global.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/**
 * 모든 에러 응답의 공통 형식 (docs/05_API명세.md 2-3).
 *
 * <pre>
 * { "status": 409, "code": "SEAT_ALREADY_TAKEN", "message": "이미 선택된 좌석입니다.", "details": { "seatIds": [101] } }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int status, String code, String message, Map<String, Object> details) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, null);
    }

    public static ErrorResponse of(ErrorCode errorCode, Map<String, Object> details) {
        return new ErrorResponse(errorCode.getStatus().value(), errorCode.name(), errorCode.getMessage(), details);
    }
}
