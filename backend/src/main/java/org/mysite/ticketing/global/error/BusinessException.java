package org.mysite.ticketing.global.error;

import java.util.Map;
import lombok.Getter;

/**
 * 업무 규칙 위반을 나타내는 예외. Service에서 던지면 GlobalExceptionHandler가 공통 에러 응답으로 바꾼다.
 *
 * <pre>
 * throw new BusinessException(ErrorCode.INVALID_SEAT_COUNT);
 * throw new BusinessException(ErrorCode.SEAT_ALREADY_TAKEN, Map.of("seatIds", takenSeatIds));
 * </pre>
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    public BusinessException(ErrorCode errorCode, Map<String, Object> details) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.details = details;
    }
}
