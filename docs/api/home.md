# 홈

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 홈 | 팀방 목록 | 내 팀방 리스트 | `F-HOM-001` |
| 홈 | 팀방 목록 | 팀방 만들기 (최대 180일, 팀 채팅방 자동 생성) | `F-HOM-002` |
| 홈 | 팀방 목록 | 초대 코드로 참여 | `F-HOM-003` |
| 홈 | 알림함 | 알림 목록·이동 | `F-HOM-004` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다.

## 공통 규칙

- 모든 API는 로그인한 사용자만 호출합니다.
- `201 Created` 응답의 `code`는 `RESOURCE_CREATED`입니다.
- 시각은 `2027-01-05T14:00:00+09:00` 형식, 날짜는 `2027-01-05` 형식입니다.
- 팀방은 마감일 + 7일이 지나면 종료됩니다. 종료된 팀방에는 참여할 수 없습니다.
- 팀원 역할은 방장 `HOST`, 팀원 `MEMBER`입니다.
- 초대 코드는 영문·숫자 8자리이며 조회·재발급은 [팀방 설정](team-settings.md)의 `F-SET-002`에서 다룹니다.

## 내 팀방 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-001` |
| Method · Path | `GET /api/v1/me/team-rooms` |
| 설명 | 홈 화면에 표시할, 내가 참여 중인 팀방 목록을 조회합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

요청 본문과 경로·쿼리 파라미터가 없습니다.

```http
GET /api/v1/me/team-rooms HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamRooms` | `array` | 예 | 팀방 목록. 없으면 빈 배열 |
| `teamRooms[].teamRoomId` | `integer` | 예 | 팀방 식별자 |
| `teamRooms[].name` | `string` | 예 | 팀방 이름 |
| `teamRooms[].courseName` | `string` | 예 | 강의명 |
| `teamRooms[].template` | `string` | 예 | `CONTEST`, `SIDE_PROJECT`, `CLASS_PROJECT`. 아이콘 표시용 |
| `teamRooms[].deadline` | `string` | 예 | 활동 마감일 |
| `teamRooms[].dDay` | `integer` | 예 | 마감일까지 남은 일수. 지났으면 음수 |
| `teamRooms[].closed` | `boolean` | 예 | 종료(마감일 + 7일 경과) 여부 |
| `teamRooms[].myRole` | `string` | 예 | `HOST`, `MEMBER` |
| `teamRooms[].unreadCount` | `integer` | 예 | 안 읽은 채팅 메시지 수 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamRooms": [
      {
        "teamRoomId": 3,
        "name": "캡스톤 1조",
        "courseName": "캡스톤디자인",
        "template": "CLASS_PROJECT",
        "deadline": "2027-01-15",
        "dDay": 18,
        "closed": false,
        "myRole": "HOST",
        "unreadCount": 12
      },
      {
        "teamRoomId": 1,
        "name": "공모전 A팀",
        "courseName": "창업 공모전",
        "template": "CONTEST",
        "deadline": "2026-12-10",
        "dDay": -18,
        "closed": true,
        "myRole": "MEMBER",
        "unreadCount": 0
      }
    ]
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |

### 동작 규칙

- 지금 참여 중인 팀방만 반환합니다. 나갔거나 강퇴된 팀방은 빠집니다.
- 진행 중인 팀방을 마감일이 가까운 순으로 먼저 놓고, 종료된 팀방은 맨 아래에 둡니다.
- `unreadCount`는 내가 마지막으로 읽은 메시지 뒤의 메시지 수입니다. 99+ 표시는 프론트엔드가 합니다.
- 팀방이 없으면 `teamRooms`가 빈 배열이고, 화면은 "아직 팀방이 없어요"를 표시합니다.
- 알림함의 새 알림 표시는 [알림 목록 조회 API](#알림-목록-조회-api)의 `hasUnread`를 씁니다.

## 팀방 만들기 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-002` |
| Method · Path | `POST /api/v1/team-rooms` |
| 설명 | 팀방을 만들고, 만든 사람을 방장으로 등록하고, 초대 코드를 발급합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `template` | `string` | 예 | `CONTEST`(공모전), `SIDE_PROJECT`(사이드 프로젝트), `CLASS_PROJECT`(수업 팀 프로젝트) |
| Body | `name` | `string` | 예 | 팀방 이름. 1~50자 |
| Body | `courseName` | `string` | 예 | 강의명. 1~50자 |
| Body | `deadline` | `string` | 예 | 활동 마감일. 오늘 이후, 오늘부터 180일 이내 |

```http
POST /api/v1/team-rooms HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "template": "CLASS_PROJECT",
  "name": "캡스톤 1조",
  "courseName": "캡스톤디자인",
  "deadline": "2027-01-15"
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamRoomId` | `integer` | 예 | 만든 팀방 식별자 |
| `inviteCode` | `string` | 예 | 초대 코드 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamRoomId": 3,
    "inviteCode": "AB12CD34"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 형식·길이 오류, 필수 입력 누락, 허용 범위를 벗어난 마감일 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |

### 동작 규칙

- 만든 사람은 방장(`HOST`)이 됩니다.
- 모든 팀방에서 겹치지 않는 초대 코드를 하나 발급합니다.
- 팀 채팅방을 함께 만듭니다.
- 미결 사항: 템플릿 3종은 기능명세서에만 있고 ERD, 기술명세서, Figma에는 없습니다. 템플릿을 둘지 기획에서 정합니다.
- 미결 사항: Figma의 팀방 만들기 화면은 연락처가 없는 사용자에게 전화번호를 필수로 받습니다. [회원가입 API](auth.md#회원가입-api)에서 연락처를 받을지와 함께 정합니다.

## 초대 코드로 팀방 확인 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-003` |
| Method · Path | `GET /api/v1/team-rooms/invitations/{inviteCode}` |
| 설명 | 참여하기 전에 초대 코드의 팀방 정보를 보여 줍니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `inviteCode` | `string` | 예 | 영문·숫자 8자리 초대 코드 |

```http
GET /api/v1/team-rooms/invitations/AB12CD34 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| `name` | `string` | 예 | 팀방 이름 |
| `courseName` | `string` | 예 | 강의명 |
| `template` | `string` | 예 | 팀방 템플릿 |
| `hostName` | `string` | 예 | 방장 이름 |
| `memberCount` | `integer` | 예 | 방장을 포함한 현재 팀원 수 |
| `alreadyJoined` | `boolean` | 예 | 내가 이미 참여 중인지 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamRoomId": 3,
    "name": "캡스톤 1조",
    "courseName": "캡스톤디자인",
    "template": "CLASS_PROJECT",
    "hostName": "유니",
    "memberCount": 4,
    "alreadyJoined": false
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `INVALID_INVITE_CODE` | 없는 코드, 재발급으로 만료된 코드, 삭제된 팀방의 코드 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 코드를 입력한 뒤의 팀방 확인 팝업과 초대 링크로 들어온 경우의 초대 모달에 씁니다.
- 이미 참여 중이면 오류 대신 `alreadyJoined: true`로 응답하고, 프론트엔드는 해당 팀방으로 이동합니다.
- 화면 문구는 `INVALID_INVITE_CODE`가 "유효하지 않은 초대 코드입니다", `TEAM_ROOM_CLOSED`가 "종료된 팀방이에요"입니다.

## 초대 코드로 참여 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-HOM-003` |
| Method · Path | `POST /api/v1/team-rooms/join` |
| 설명 | 초대 코드로 팀방에 팀원으로 참여합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `inviteCode` | `string` | 예 | 영문·숫자 8자리 초대 코드 |

```http
POST /api/v1/team-rooms/join HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "inviteCode": "AB12CD34"
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamRoomId` | `integer` | 예 | 참여한 팀방 식별자 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamRoomId": 3
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 코드 누락, 형식 오류 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `INVALID_INVITE_CODE` | 유효하지 않은 코드 |
| `409` | `ALREADY_TEAM_ROOM_MEMBER` | 이미 참여 중인 팀방 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 팀원(`MEMBER`)으로 참여하며, 참여 전 채팅은 모두 읽은 것으로 처리합니다.
- 나갔거나 강퇴됐던 팀원도 다시 참여할 수 있습니다.
- `ALREADY_TEAM_ROOM_MEMBER`는 `data`가 `null`이므로 프론트엔드는 [초대 코드로 팀방 확인 API](#초대-코드로-팀방-확인-api)의 `teamRoomId`로 이동합니다.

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
- 저장된 `type`과 `targetId`를 반환합니다.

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
- 저장된 `type`과 `targetId`를 반환합니다.
