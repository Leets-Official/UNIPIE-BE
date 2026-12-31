# 캘린더

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 캘린더 | 일정 등록·조회 | `F-CAL-001` |
| 팀방 | 캘린더 | 회의 시간 정하기 만들기·입력 | `F-CAL-002` |
| 팀방 | 캘린더 | 회의 시간 추천·확정 | `F-CAL-003` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 백엔드 기능 명세의 `F-CAL-004`, `F-CAL-005`에 해당합니다.

## 공통 규칙

- 모든 API는 로그인한 팀원만 호출합니다. 팀원이 아니면 대상이 없는 것처럼 `404`로 응답합니다.
- 날짜와 시각을 함께 보내는 필드는 ISO 8601 형식으로 작성합니다. 응답은 `2027-01-05T14:00:00+09:00`처럼 한국 시각으로 반환합니다. 요청에 다른 오프셋이 있으면 같은 순간의 한국 시각으로 변환하고, 오프셋이 없으면 한국 시각으로 해석합니다.
- 날짜만 받는 필드는 `YYYY-MM-DD`, 후보 날짜에 반복하는 시각은 `HH:mm` 형식을 사용합니다.
- 팀방이 종료(마감일 + 7일)되면 조회만 되고, 변경 요청은 `409 TEAM_ROOM_CLOSED`로 거부합니다.

회의를 정하는 순서는 **일정 만들기 → 투표 만들기 → 가능 시간 입력 → 확정**입니다.

| 투표 상태 | 의미 | 가능 시간 입력 | 확정 |
| --- | --- | --- | --- |
| `COLLECTING` | 마감 전 | 가능 | 불가 |
| `WAITING_CONFIRM` | 마감 지남 | 가능 | 가능 |
| `CONFIRMED` | 확정됨 | 불가 | 불가 |

## 일정 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-001` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/calendar-events` |
| 설명 | 기간 안의 일정, 투표 중인 일정, 역할 마감일을 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Query | `from` | `string` | 예 | 조회 시작 날짜 |
| Query | `to` | `string` | 예 | 조회 끝 날짜. `from`과 같은 날부터 가능하며, 양 끝 날짜를 포함해 최대 62일 |

```http
GET /api/v1/team-rooms/3/calendar-events?from=2027-01-01&to=2027-01-31 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `events` | `array` | 예 | 시각이 정해진 일정 |
| `events[].eventId` | `integer` | 예 | 일정 식별자 |
| `events[].title` | `string` | 예 | 제목 |
| `events[].description` | `string` | 아니요 | 내용 |
| `events[].location` | `string` | 아니요 | 장소 또는 링크 |
| `events[].startAt`, `events[].endAt` | `string` | 예 | 시작·종료 시각 |
| `events[].createdBy` | `integer` | 예 | 만든 사람 |
| `pollingEvents` | `array` | 예 | 투표 중인 일정. 시각이 없어 기간과 상관없이 모두 포함 |
| `pollingEvents[].eventId`, `pollId` | `integer` | 예 | 일정과 투표 식별자 |
| `pollingEvents[].title` | `string` | 예 | 제목 |
| `pollingEvents[].status` | `string` | 예 | `COLLECTING` 또는 `WAITING_CONFIRM` |
| `roleDeadlines` | `array` | 예 | 기간 안의 역할 마감일 |
| `roleDeadlines[].roleId` | `integer` | 예 | 역할 식별자 |
| `roleDeadlines[].title` | `string` | 예 | 역할 제목 |
| `roleDeadlines[].dueDate` | `string` | 예 | 역할 마감일 (`YYYY-MM-DD`) |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "events": [
      {
        "eventId": 7,
        "title": "중간 점검 회의",
        "description": null,
        "location": "도서관 3층",
        "startAt": "2027-01-05T14:00:00+09:00",
        "endAt": "2027-01-05T15:00:00+09:00",
        "createdBy": 10
      }
    ],
    "pollingEvents": [
      { "eventId": 8, "pollId": 2, "title": "발표 연습", "status": "COLLECTING" }
    ],
    "roleDeadlines": []
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 날짜가 없거나 형식·범위가 올바르지 않음 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "to",
      "reason": "조회 기간은 최대 62일까지 허용됩니다."
    }
  ]
}
```

### 동작 규칙

- 시각이 정해진 일정은 조회 기간과 겹치면 포함합니다. 기간이 시작되는 시각에 종료되는 일정은 제외합니다.
- 역할 마감일은 양 끝 날짜를 포함해 조회합니다. `roleDeadlines[]`의 추가 필드는 진행 현황 담당자와 정합니다.

## 일정 만들기 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-001` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/calendar-events` |
| 설명 | 일정을 만듭니다. 시각을 비우면 투표로 정할 일정이 됩니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `title` | `string` | 예 | 1~100자 |
| Body | `description` | `string` | 아니요 | 내용, 회의 목적. UTF-8로 최대 65,535바이트 |
| Body | `location` | `string` | 아니요 | 최대 255자 |
| Body | `startAt`, `endAt` | `string` | 아니요 | 둘 다 넣거나 둘 다 비움. `startAt` < `endAt` |

```http
POST /api/v1/team-rooms/3/calendar-events HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "발표 연습",
  "location": "온라인"
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "eventId": 8 }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 길이 초과, 시각 조건 위반 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "title",
      "reason": "제목은 1자 이상 100자 이하여야 합니다."
    }
  ]
}
```

### 동작 규칙

- 시각을 비운 일정은 투표를 만들어야 캘린더에 보입니다.
- 미결 사항: 일정 수정·삭제 API가 필요한지 (받은 명세에 없음).

## 회의 투표 만들기 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-002` |
| Method · Path | `POST /api/v1/calendar-events/{eventId}/meeting-poll` |
| 설명 | 일정에 회의 시간 투표를 붙입니다. |
| 인증 · 권한 | 일정을 만든 사람 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `eventId` | `integer` | 예 | 시각이 비어 있는 일정 |
| Body | `candidateDates` | `array` | 예 | 후보 날짜 1~31개, 중복 불가 |
| Body | `dayStartTime`, `dayEndTime` | `string` | 예 | `HH:mm`, 15분 단위. 시작 < 끝 |
| Body | `deadlineAt` | `string` | 예 | 투표 마감 시각. 현재 이후 |
| Body | `durationMinutes` | `integer` | 예 | 회의 시간. 15의 배수이고 하루 시간대 이하 |

```http
POST /api/v1/calendar-events/8/meeting-poll HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "candidateDates": ["2027-01-05", "2027-01-07"],
  "dayStartTime": "09:00",
  "dayEndTime": "18:00",
  "deadlineAt": "2027-01-03T23:00:00+09:00",
  "durationMinutes": 60
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "pollId": 2 }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 입력 조건 위반 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_EVENT_CREATOR` | 일정을 만든 사람이 아님 |
| `404` | `EVENT_NOT_FOUND` | 일정이 없거나 팀원이 아님 |
| `409` | `POLL_ALREADY_EXISTS` | 이 일정에 이미 투표가 있음 |
| `409` | `EVENT_ALREADY_SCHEDULED` | 이미 시각이 정해진 일정 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

```json
{
  "success": false,
  "code": "POLL_ALREADY_EXISTS",
  "message": "이 일정에 이미 진행 중인 투표가 있습니다.",
  "data": null
}
```

### 동작 규칙

- 후보 날짜마다 시간대를 15분 칸으로 나눠 저장합니다.
- 투표 생성 시점의 팀원 전체를 투표 대상자로 등록합니다. 생성 후 합류한 팀원은 이 투표에 참여할 수 없습니다.
- 상태는 `COLLECTING`으로 시작합니다. 위 작업은 한 번에 성공하거나 모두 취소합니다.
- 투표 대상자 목록은 유지합니다. 팀방을 나간 팀원은 투표할 수 없으며, 기존 선택도 집계에서 제외합니다.

## 투표 현황 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-002`, `F-CAL-003` |
| Method · Path | `GET /api/v1/meeting-polls/{pollId}` |
| 설명 | 시간 칸별 인원, 팀원의 투표 여부, 추천 시간을 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `pollId` | `integer` | 예 | 투표 식별자 |

```http
GET /api/v1/meeting-polls/2 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `pollId`, `eventId` | `integer` | 예 | 투표와 일정 식별자 |
| `status` | `string` | 예 | 투표 상태 |
| `deadlineAt` | `string` | 예 | 마감 시각 |
| `durationMinutes` | `integer` | 예 | 회의 시간 |
| `slots` | `array` | 예 | `timeSlotId`, `startAt`, `availableCount` |
| `participants` | `array` | 예 | `userId`, `name`, `voted`. 투표 대상자 중 현재 팀방에 있는 팀원 |
| `mySlotIds` | `array` | 예 | 내가 고른 칸 |
| `recommendations` | `array` | 예 | `rank`, `startTimeSlotId`, `startAt`, `endAt`, `availableCount`. 최대 3개 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "pollId": 2,
    "eventId": 8,
    "status": "WAITING_CONFIRM",
    "deadlineAt": "2027-01-03T23:00:00+09:00",
    "durationMinutes": 60,
    "slots": [
      { "timeSlotId": 101, "startAt": "2027-01-05T14:00:00+09:00", "availableCount": 4 }
    ],
    "participants": [
      { "userId": 10, "name": "유니", "voted": true }
    ],
    "mySlotIds": [101],
    "recommendations": [
      {
        "rank": 1,
        "startTimeSlotId": 101,
        "startAt": "2027-01-05T14:00:00+09:00",
        "endAt": "2027-01-05T15:00:00+09:00",
        "availableCount": 4
      }
    ]
  }
}
```

`slots`는 예시로 한 칸만 적었습니다. 실제로는 모든 칸이 들어갑니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `POLL_NOT_FOUND` | 투표가 없거나 팀원이 아님 |

```json
{
  "success": false,
  "code": "POLL_NOT_FOUND",
  "message": "투표를 찾을 수 없습니다.",
  "data": null
}
```

### 동작 규칙

- 추천은 회의 시간만큼 **이어진 칸을 모두 고른 사람 수**가 많은 순서입니다. 같으면 빠른 시간이 앞섭니다.
- 날짜를 넘겨 잇지 않습니다. 가능 인원이 0명인 시간은 추천하지 않습니다. 추천할 시간이 없으면 추천 목록을 빈 배열로 반환합니다.
- 1~3순위는 시간이 서로 겹치지 않게 고릅니다. 다음 순위를 고를 때 이미 선택한 추천 시간과 겹치는 후보를 제외합니다.

## 가능 시간 입력 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-002` |
| Method · Path | `PUT /api/v1/meeting-polls/{pollId}/availabilities/me` |
| 설명 | 내 가능 시간을 등록하거나 통째로 바꿉니다. |
| 인증 · 권한 | 투표 대상자 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `pollId` | `integer` | 예 | 투표 식별자 |
| Body | `timeSlotIds` | `array` | 예 | 고른 칸 전체. 빈 배열은 "가능한 시간 없음" |

```http
PUT /api/v1/meeting-polls/2/availabilities/me HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "timeSlotIds": [101, 102, 103, 104]
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 중복된 칸, 이 투표의 칸이 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_POLL_PARTICIPANT` | 팀원이지만 투표 대상자가 아님 |
| `404` | `POLL_NOT_FOUND` | 투표가 없거나 팀원이 아님 |
| `409` | `POLL_CLOSED` | 확정된 투표 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "timeSlotIds",
      "reason": "중복되거나 유효하지 않은 시간 칸이 포함되어 있습니다."
    }
  ]
}
```

### 동작 규칙

- 기존 선택을 지우고 새 선택을 저장하며, 투표 시각을 갱신합니다. 한 번에 성공하거나 모두 취소합니다.
- 확정 전까지는 마감 시각이 지나도 수정할 수 있습니다.

## 회의 확정 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CAL-003` |
| Method · Path | `POST /api/v1/meeting-polls/{pollId}/confirm` |
| 설명 | 시작 시간을 골라 회의를 확정합니다. |
| 인증 · 권한 | 일정을 만든 사람 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `pollId` | `integer` | 예 | 투표 식별자 |
| Body | `startTimeSlotId` | `integer` | 예 | 시작 칸. 회의 시간만큼 이어진 칸이 있어야 함 |

```http
POST /api/v1/meeting-polls/2/confirm HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "startTimeSlotId": 101
}
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "eventId": 8,
    "startAt": "2027-01-05T14:00:00+09:00",
    "endAt": "2027-01-05T15:00:00+09:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 이 투표의 칸이 아니거나 이어진 칸이 부족함 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_EVENT_CREATOR` | 만든 사람이 아님 |
| `404` | `POLL_NOT_FOUND` | 투표가 없거나 팀원이 아님 |
| `409` | `POLL_NOT_CONFIRMABLE` | `WAITING_CONFIRM` 상태가 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

```json
{
  "success": false,
  "code": "POLL_NOT_CONFIRMABLE",
  "message": "확정할 수 없는 투표 상태입니다.",
  "data": null
}
```

### 동작 규칙

- 일정의 시작·종료 시각, 투표 상태, 확정 시각을 한 번에 저장합니다.
- 수동 확정은 투표 마감 시각부터 가능합니다. 추천 목록이 비어 있어도 투표 범위에서 회의 길이를 충족하는 시간대를 선택할 수 있습니다.
- 마감 6시간 뒤 1순위 자동 확정은 후속 구현 범위입니다. 수동 확정과 겹쳐도 한 번만 확정합니다.

## 투표 취소 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | 없음 (추가하기로 한 기능) |
| Method · Path | `DELETE /api/v1/meeting-polls/{pollId}` |
| 설명 | 진행 중인 투표를 취소하고 삭제합니다. |
| 인증 · 권한 | 일정을 만든 사람 |

### 요청

요청 본문이 없습니다.

```http
DELETE /api/v1/meeting-polls/2 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_EVENT_CREATOR` | 만든 사람이 아님 |
| `404` | `POLL_NOT_FOUND` | 투표가 없거나 팀원이 아님 |
| `409` | `POLL_CLOSED` | 이미 확정된 투표 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

```json
{
  "success": false,
  "code": "POLL_CLOSED",
  "message": "이미 확정된 투표는 취소할 수 없습니다.",
  "data": null
}
```

### 동작 규칙

- 투표, 시간 칸, 투표 대상자, 입력한 가능 시간을 삭제합니다.
- 시각이 정해지지 않은 일정도 함께 삭제합니다. 남겨도 캘린더에 보이지 않기 때문입니다. 다시 투표하려면 일정부터 새로 만듭니다.
- 삭제는 한 번에 성공하거나 모두 취소합니다.
