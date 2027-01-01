package com.unipie.backend.error;

public enum ApiError {
    INVALID_INPUT_VALUE(400, "입력값이 올바르지 않습니다."),
    UNSUPPORTED_PROVIDER(400, "지원하지 않는 로그인 방식입니다."),
    UNAUTHENTICATED(401, "인증이 필요합니다."),
    INVALID_SOCIAL_TOKEN(401, "로그인에 실패했어요. 다시 시도해 주세요."),
    NOT_EVENT_CREATOR(403, "일정을 만든 사람만 할 수 있습니다."),
    NOT_POLL_PARTICIPANT(403, "투표 대상자가 아닙니다."),
    NOTIFICATION_NOT_FOUND(404, "알림을 찾을 수 없습니다."),
    TEAM_ROOM_NOT_FOUND(404, "팀방을 찾을 수 없습니다."),
    EVENT_NOT_FOUND(404, "일정을 찾을 수 없습니다."),
    POLL_NOT_FOUND(404, "투표를 찾을 수 없습니다."),
    TEAM_ROOM_CLOSED(409, "종료된 팀방입니다."),
    EVENT_ALREADY_SCHEDULED(409, "이미 시각이 정해진 일정입니다."),
    POLL_ALREADY_EXISTS(409, "이 일정에 이미 투표가 있습니다."),
    POLL_CLOSED(409, "이미 확정된 투표입니다."),
    POLL_NOT_CONFIRMABLE(409, "확정 가능한 투표가 아닙니다."),
    INTERNAL_ERROR(500, "요청을 처리하는 중 오류가 발생했습니다.");

    private final int status;
    private final String message;

    ApiError(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public ApiException exception() {
        return new ApiException(this);
    }
}
