# 홈

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 홈 | 팀방 목록 | 내 팀방 리스트 | `F-HOM-001` |
| 홈 | 팀방 목록 | 팀방 만들기 (최대 180일, 팀 채팅방 자동 생성) | `F-HOM-002` |
| 홈 | 팀방 목록 | 초대 코드로 참여 | `F-HOM-003` |
| 홈 | 알림함 | 알림 목록·이동 | `F-HOM-004` |

> 아래 알림함 API는 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 백엔드 기능 명세의 `F-NOT-004`에 해당합니다.

## 알림 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-004` |
| Method · Path | `GET /api/v1/me/notifications` |
| 설명 | 내 알림을 최신순으로 조회하고, 읽지 않은 알림이 있는지 알려줍니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Query | `cursor` | `integer` | 아니요 | 앞 응답의 `nextCursor`. 없으면 최신부터 조회 |
| Query | `size` | `integer` | 아니요 | 기본 20, 최대 50 |

```http
GET /api/v1/me/notifications?size=20 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `hasUnread` | `boolean` | 예 | 읽지 않은 알림이 하나라도 있는지 (이번 목록 밖 포함) |
| `notifications` | `array` | 예 | 알림 목록. 없으면 빈 배열 |
| `notifications[].notificationId` | `integer` | 예 | 알림 식별자 |
| `notifications[].type` | `string` | 예 | 알림 종류. 아래 표 참고 |
| `notifications[].teamRoomId` | `integer` | 예 | 알림이 발생한 팀방 |
| `notifications[].targetId` | `integer` | 아니요 | 이동할 대상. 대상이 없으면 `null` |
| `notifications[].message` | `string` | 예 | 알림 문구 |
| `notifications[].read` | `boolean` | 예 | 읽음 여부 |
| `notifications[].createdAt` | `string` | 예 | 보낸 시각 |
| `nextCursor` | `integer` | 아니요 | 다음 목록이 없으면 `null` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "hasUnread": true,
    "notifications": [
      {
        "notificationId": 31,
        "type": "NOTICE_CREATED",
        "teamRoomId": 3,
        "targetId": 12,
        "message": "새 공지가 등록됐어요.",
        "read": false,
        "createdAt": "2027-01-05T14:00:00+09:00"
      }
    ],
    "nextCursor": null
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `400` | `INVALID_INPUT_VALUE` | `cursor` 또는 `size`가 허용 범위를 벗어남 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "size",
      "reason": "1 이상 50 이하의 값이어야 합니다."
    }
  ]
}
```

### 동작 규칙

- 본인이 받은 알림만 조회합니다.
- 채팅 알림은 알림함에 저장하지 않습니다.
- 조회만으로는 읽음 처리하지 않습니다.

| `type` | 상황 | 받는 사람 |
| --- | --- | --- |
| `LEAVE_REQUESTED` | 나가기 요청 | 방장 |
| `LEAVE_APPROVED` | 나가기 승인 | 요청한 팀원 |
| `LEAVE_REJECTED` | 나가기 거절 | 요청한 팀원 |
| `OWNER_DELEGATED` | 방장 위임 | 위임받은 팀원 |
| `MEMBER_KICKED` | 강퇴 | 강퇴된 팀원 |
| `CONTACT_VIEWED` | 연락처 열람 | 열람 대상 팀원 |
| `NOTICE_CREATED` | 공지 등록 | 작성자를 뺀 팀원 |
| `ROLE_DEADLINE` | 역할 마감 임박 | 결과물을 등록하지 않은 담당자 |
| `TEAM_ROOM_CLOSING` | 팀방 종료 예고 | 팀원 전체 |
| `MEETING_VOTE_REQUEST` | 회의 시간 입력 요청 | 미투표 팀원 |

미결 사항: 종류별 `targetId`가 가리키는 대상과 이동 화면 (`MEETING_VOTE_REQUEST`는 캘린더).

## 알림 읽음 처리 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-004` |
| Method · Path | `PATCH /api/v1/me/notifications/{notificationId}/read` |
| 설명 | 알림을 읽음으로 바꾸고 이동할 대상을 알려줍니다. |
| 인증 · 권한 | 알림을 받은 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `notificationId` | `integer` | 예 | 알림 식별자 |

```http
PATCH /api/v1/me/notifications/31/read HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `type` | `string` | 예 | 알림 종류 |
| `teamRoomId` | `integer` | 예 | 이동할 팀방 |
| `targetId` | `integer` | 아니요 | 이동할 대상. 대상이 없으면 `null` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "type": "NOTICE_CREATED",
    "teamRoomId": 3,
    "targetId": 12
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `NOTIFICATION_NOT_FOUND` | 알림이 없거나 본인의 알림이 아님 |

```json
{
  "success": false,
  "code": "NOTIFICATION_NOT_FOUND",
  "message": "알림을 찾을 수 없습니다.",
  "data": null
}
```

### 동작 규칙

- 이미 읽은 알림을 다시 요청해도 성공하며, 처음 읽은 시각은 바꾸지 않습니다.
- 남의 알림은 있는지 드러나지 않도록 `404`로 응답합니다.
