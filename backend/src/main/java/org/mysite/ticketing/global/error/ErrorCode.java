package org.mysite.ticketing.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * API 에러 코드 목록.
 * docs/05_API명세.md 3장(에러 코드)과 1:1로 맞춘다. 괄호 안은 docs/04_업무규칙.md의 규칙 번호.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "로그인 정보가 만료되었습니다. 다시 로그인해 주세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 정보를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."),

    // 회원 (M1)
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),

    // 예매 (B1 ~ B7)
    BOOKING_NOT_OPEN(HttpStatus.BAD_REQUEST, "아직 예매 오픈 전입니다."),
    BOOKING_CLOSED(HttpStatus.BAD_REQUEST, "예매가 마감되었습니다."),
    INVALID_SEAT_COUNT(HttpStatus.BAD_REQUEST, "좌석은 1~4석까지 선택할 수 있습니다."),
    SEAT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "1인당 최대 4석까지 예매할 수 있습니다."),
    INVALID_SEAT(HttpStatus.BAD_REQUEST, "선택할 수 없는 좌석입니다."),
    SEAT_ALREADY_TAKEN(HttpStatus.CONFLICT, "이미 선택된 좌석입니다."),
    PENDING_BOOKING_EXISTS(HttpStatus.CONFLICT, "결제 대기 중인 예매가 있습니다."),
    INVALID_BOOKING_STATUS(HttpStatus.BAD_REQUEST, "처리할 수 없는 예매 상태입니다."),

    // 결제 (P3 ~ P5)
    PAYMENT_EXPIRED(HttpStatus.BAD_REQUEST, "결제 시간이 초과되었습니다."),
    INVALID_PAYMENT_AMOUNT(HttpStatus.BAD_REQUEST, "결제 금액이 올바르지 않습니다."),
    ALREADY_PAID(HttpStatus.CONFLICT, "이미 결제된 예매입니다."),

    // 취소 (C3)
    CANCEL_PERIOD_OVER(HttpStatus.BAD_REQUEST, "취소 가능 기간이 지났습니다."),

    // 리뷰 (R1, R2)
    REVIEW_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "관람한 공연만 리뷰를 작성할 수 있습니다."),
    REVIEW_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 리뷰를 작성했습니다.");

    private final HttpStatus status;
    private final String message;
}
