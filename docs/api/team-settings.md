# 팀방 설정

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 팀방 설정 | 팀방 이름·마감일 수정 | `F-SET-001` |
| 팀방 | 팀방 설정 | 초대 링크 공유·재발급 | `F-SET-002` |
| 팀방 | 팀방 설정 | 팀 나가기 요청 | `F-SET-003` |
| 팀방 | 팀방 설정 | 나가기 승인·거절 | `F-SET-004` |
| 팀방 | 팀방 설정 | 방장 위임 | `F-SET-005` |
| 팀방 | 팀방 설정 | 팀원 강퇴 | `F-SET-006` |
| 팀방 | 팀방 설정 | 팀원 연락처 열람 (방장 전용) | `F-SET-007` |
| 팀방 | 팀방 설정 | 팀방 삭제 (방장 혼자일 때) | `F-SET-008` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다.

## 공통 규칙

- 팀원이 아니면(나감·강퇴 포함) 대상이 없는 것처럼 `404 TEAM_ROOM_NOT_FOUND`로 응답합니다.
- 권한은 **팀원 여부 → 방장 여부 → 팀방 종료 여부** 순서로 확인합니다.
- 팀방이 종료(마감일 + 7일)되면 조회만 되고, 변경 요청은 `409 TEAM_ROOM_CLOSED`로 거부합니다. 연락처 열람도 거부합니다.
- 시각은 `2027-01-05T14:00:00` 형식, 날짜는 `2027-01-05` 형식입니다.
- 팀원 역할은 방장 `HOST`, 팀원 `MEMBER`입니다.
- 초대 코드로 참여는 [홈](home.md)의 `F-HOM-003`에서 다룹니다.
- 내 역할과 팀방 종료 여부처럼 팀방의 모든 화면이 함께 쓰는 정보는 이 문서에서 다루지 않습니다.
- 미결 사항: UI의 [내 참여 정보 수정](학번·학과·전화번호)은 IA에 없고, 연락처를 계정 단위로 관리하는 [마이페이지](my-page.md)와도 맞지 않습니다. 팀방별 참여 정보를 둘지 기획에서 정합니다.

## 팀방 기본 정보 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-001`, `F-SET-003`, `F-SET-008` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/settings` |
| 설명 | 팀방 설정의 기본 정보 화면에 필요한 정보를 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/settings HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `name` | `string` | 예 | 팀방 이름 |
| `courseName` | `string` | 예 | 강의명 |
| `deadline` | `string` | 예 | 활동 마감일 |
| `memberCount` | `integer` | 예 | 방장을 포함한 현재 팀원 수. 1이면 팀방을 삭제할 수 있음 |
| `leaveRequestPending` | `boolean` | 예 | 내가 보낸 나가기 요청이 승인 대기 중인지 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "name": "서비스 디자인 스튜디오",
    "courseName": "서비스 디자인",
    "deadline": "2027-01-10",
    "memberCount": 4,
    "leaveRequestPending": false
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 종료된 팀방도 조회할 수 있습니다.
- 방장은 나가기를 요청할 수 없으므로 `leaveRequestPending`이 항상 `false`입니다.

## 팀방 기본 정보 수정 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-001` |
| Method · Path | `PATCH /api/v1/team-rooms/{teamRoomId}` |
| 설명 | 팀방 이름, 강의명, 활동 마감일을 수정합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `name` | `string` | 아니요 | 1~50자 |
| Body | `courseName` | `string` | 아니요 | 강의명. 1~50자 |
| Body | `deadline` | `string` | 아니요 | 활동 마감일. 오늘 이후, 팀방 생성일부터 180일 이내 |

```http
PATCH /api/v1/team-rooms/3 HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "name": "서비스 디자인 스튜디오",
  "courseName": "서비스 디자인",
  "deadline": "2027-01-20"
}
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| `name` | `string` | 예 | 수정 후 이름 |
| `courseName` | `string` | 예 | 수정 후 강의명 |
| `deadline` | `string` | 예 | 수정 후 마감일 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamRoomId": 3,
    "name": "서비스 디자인 스튜디오",
    "courseName": "서비스 디자인",
    "deadline": "2027-01-20"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 형식·길이 오류, `null`, 허용 범위를 벗어난 마감일 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 요청에 담긴 필드만 수정하고, 생략한 필드는 그대로 둡니다. 모든 필드에 `null`은 보낼 수 없습니다.
- 마감일을 바꾸면 종료일(마감일 + 7일)도 함께 바뀝니다.
- 하나라도 검증에 실패하면 아무것도 바꾸지 않습니다.

## 초대 코드 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-002` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/invite-code` |
| 설명 | 초대 관리 화면에 표시하고 초대 링크로 공유할 코드를 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/invite-code HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `inviteCode` | `string` | 예 | 영문·숫자 8자리 초대 코드 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "inviteCode": "AB12CD34" }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 방장과 팀원 모두 초대 링크를 공유할 수 있습니다. 링크와 공유 문구는 프론트엔드가 이 코드로 만듭니다.

## 초대 코드 재발급 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-002` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/invite-code/reissue` |
| 설명 | 새 초대 코드를 발급하고 기존 코드와 링크를 만료합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
POST /api/v1/team-rooms/3/invite-code/reissue HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `inviteCode` | `string` | 예 | 새 초대 코드 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "inviteCode": "ZX98YW76" }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 팀방마다 코드는 하나입니다. 재발급하면 기존 코드와 링크는 바로 사용할 수 없습니다.
- 코드는 모든 팀방에서 겹치지 않아야 합니다.

## 팀원 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005`, `F-SET-006`, `F-SET-007` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/members` |
| 설명 | 팀원 관리 화면에 표시하고 위임, 강퇴, 연락처 열람 대상을 고를 팀원 목록을 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/members HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `members` | `array` | 예 | 현재 팀원 목록 |
| `members[].userId` | `integer` | 예 | 사용자 식별자 |
| `members[].name` | `string` | 예 | 이름 |
| `members[].role` | `string` | 예 | `HOST` 또는 `MEMBER` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "members": [
      { "userId": 10, "name": "유니", "role": "HOST" },
      { "userId": 11, "name": "파이", "role": "MEMBER" }
    ]
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 나가거나 강퇴된 사람은 포함하지 않습니다.
- 나, 방장, 나머지 팀원 순서로 정렬하고, 나머지 팀원은 참여한 순서로 둡니다. 내가 방장이면 나 다음에 바로 나머지 팀원이 옵니다.
- 연락처는 내려주지 않습니다. 연락처 열람 API로만 조회합니다.

## 나가기 요청 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-003` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/leave-requests` |
| 설명 | 방장에게 팀 나가기를 요청합니다. |
| 인증 · 권한 | 방장을 뺀 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `reason` | `string` | 예 | 나가는 이유. 1~100자 |

```http
POST /api/v1/team-rooms/3/leave-requests HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "reason": "개인 사정으로 활동이 어려워요"
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 나가기 요청 식별자 |
| `status` | `string` | 예 | `PENDING` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 5,
    "status": "PENDING"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 이유가 없거나 길이 초과 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `HOST_CANNOT_LEAVE` | 방장이 요청함. 방장은 위임하고 나가야 함 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `LEAVE_REQUEST_ALREADY_PENDING` | 이미 대기 중인 요청이 있음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 방장에게 `LEAVE_REQUESTED` 알림과 푸시를 보냅니다.
- 방장이 3일 동안 처리하지 않으면 한 번 더 알립니다.
- 동시에 여러 번 요청해도 대기 중인 요청은 하나만 만듭니다.
- 미결 사항: 종료된 팀방에서 나가기를 막을지. 기획에 직접 적힌 내용은 없고, 종료된 팀방의 쓰기 요청을 모두 막는다는 규칙을 따랐습니다. 막으면 종료된 팀방을 내 팀방 목록에서 없앨 방법이 없으므로, 목록에서 숨기는 기능이 필요한지도 함께 정합니다.
- 미결 사항: 나가기 요청이 대기 중일 때 팀방이 종료되면 승인·거절·취소를 할 수 없습니다. 종료할 때 자동으로 `CANCELED`로 바꿀지 정합니다.

## 나가기 요청 취소 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-003` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/leave-requests/me` |
| 설명 | 대기 중인 내 나가기 요청을 취소합니다. |
| 인증 · 권한 | 나가기를 요청한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
DELETE /api/v1/team-rooms/3/leave-requests/me HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `LEAVE_REQUEST_NOT_FOUND` | 대기 중인 내 요청이 없음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 요청을 삭제하지 않고 상태를 `CANCELED`로 바꿉니다. 취소한 뒤 다시 요청할 수 있습니다.

## 나가기 요청 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-004` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/leave-requests` |
| 설명 | 팀원 관리 화면에서 처리할 대기 중인 나가기 요청을 조회합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/leave-requests HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `leaveRequests` | `array` | 예 | 대기 중인 요청. 오래된 순, 없으면 빈 배열 |
| `leaveRequests[].requestId` | `integer` | 예 | 나가기 요청 식별자 |
| `leaveRequests[].userId` | `integer` | 예 | 요청한 팀원 |
| `leaveRequests[].name` | `string` | 예 | 요청한 팀원 이름 |
| `leaveRequests[].reason` | `string` | 예 | 나가는 이유 |
| `leaveRequests[].createdAt` | `string` | 예 | 요청 시각 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "leaveRequests": [
      {
        "requestId": 5,
        "userId": 11,
        "name": "유니",
        "reason": "개인 사정으로 활동이 어려워요",
        "createdAt": "2027-01-05T14:00:00"
      }
    ]
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 승인·거절·취소된 요청은 포함하지 않습니다.

## 나가기 승인 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-004` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/leave-requests/{requestId}/approve` |
| 설명 | 팀원의 나가기 요청을 승인합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `requestId` | `integer` | 예 | 나가기 요청 식별자 |

```http
POST /api/v1/team-rooms/3/leave-requests/5/approve HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 나가기 요청 식별자 |
| `status` | `string` | 예 | `APPROVED` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 5,
    "status": "APPROVED"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `LEAVE_REQUEST_NOT_FOUND` | 이 팀방의 요청이 아니거나 없음 |
| `409` | `LEAVE_REQUEST_ALREADY_HANDLED` | 이미 승인·거절·취소된 요청 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 팀원 상태를 `LEFT`로 바꾸고, 완료하지 않은 역할의 담당자를 비웁니다. 한 번에 성공하거나 모두 취소합니다.
- 나가는 팀원이 대기 중인 위임하고 나가기 요청의 대상이면, 그 요청도 같은 트랜잭션에서 `CANCELED`로 바꿉니다.
- 채팅에 "○○님이 팀방에서 나갔어요" 시스템 메시지를 남기고, 요청한 사람에게 `LEAVE_APPROVED` 알림과 푸시를 보냅니다.
- 승인, 거절, 취소가 겹쳐도 한 번만 처리합니다.

## 나가기 거절 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-004` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/leave-requests/{requestId}/reject` |
| 설명 | 팀원의 나가기 요청을 거절합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `requestId` | `integer` | 예 | 나가기 요청 식별자 |

```http
POST /api/v1/team-rooms/3/leave-requests/5/reject HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 나가기 요청 식별자 |
| `status` | `string` | 예 | `REJECTED` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 5,
    "status": "REJECTED"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `LEAVE_REQUEST_NOT_FOUND` | 이 팀방의 요청이 아니거나 없음 |
| `409` | `LEAVE_REQUEST_ALREADY_HANDLED` | 이미 승인·거절·취소된 요청 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 요청한 사람에게 `LEAVE_REJECTED` 알림과 푸시를 보냅니다. 거절된 뒤 다시 요청할 수 있습니다.
- 승인, 거절, 취소가 겹쳐도 한 번만 처리합니다.

## 방장 위임 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `PUT /api/v1/team-rooms/{teamRoomId}/host` |
| 설명 | 방장을 다른 팀원에게 바로 위임합니다. 기존 방장은 팀원으로 남습니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `toUserId` | `integer` | 예 | 위임받을 팀원. 본인은 불가 |

```http
PUT /api/v1/team-rooms/3/host HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "toUserId": 11
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 타입 오류 |
| `400` | `INVALID_TRANSFER_TARGET` | 대상이 본인이거나 현재 팀원이 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `HOST_TRANSFER_ALREADY_PENDING` | 대기 중인 위임하고 나가기 요청이 있음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 대상은 `HOST`, 기존 방장은 `MEMBER`가 됩니다. 두 사람의 역할 변경은 한 번에 성공하거나 모두 취소하며, 방장은 항상 한 명입니다.
- 대상의 수락은 필요 없습니다. 새 방장은 다시 다른 팀원에게 위임할 수 있습니다.
- 대상에게 `OWNER_DELEGATED` 알림과 푸시를 보냅니다.

## 위임하고 나가기 요청 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/host-transfers` |
| 설명 | 다른 팀원에게 방장을 맡기고 팀방에서 나가기를 요청합니다. 대상이 수락해야 처리됩니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `toUserId` | `integer` | 예 | 위임받을 팀원. 본인은 불가 |

```http
POST /api/v1/team-rooms/3/host-transfers HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "toUserId": 11
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 위임 요청 식별자 |
| `status` | `string` | 예 | `PENDING` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 7,
    "status": "PENDING"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 타입 오류 |
| `400` | `INVALID_TRANSFER_TARGET` | 대상이 본인이거나 현재 팀원이 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `HOST_TRANSFER_ALREADY_PENDING` | 대기 중인 위임하고 나가기 요청이 있음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 대기 요청을 저장합니다. 대상이 수락하기 전까지 방장은 바뀌지 않습니다.
- 동시에 여러 번 요청해도 대기 중인 요청은 팀방마다 하나만 만듭니다.
- 미결 사항: 요청을 받은 사람에게 보낼 알림 종류가 [알림함](home.md)에 없습니다. 기술명세서의 `HOST_TRANSFER_REQUESTED`를 추가할지 [#4](https://github.com/Leets-Official/UNIPIE-BE/issues/4)에서 함께 정합니다.
- 대기 중에 대상이 나가거나 강퇴되면 요청을 자동으로 `CANCELED`로 바꿉니다.

## 위임하고 나가기 요청 취소 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/host-transfers/me` |
| 설명 | 대기 중인 내 위임하고 나가기 요청을 취소합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
DELETE /api/v1/team-rooms/3/host-transfers/me HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `HOST_TRANSFER_NOT_FOUND` | 대기 중인 내 요청이 없음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 요청을 삭제하지 않고 상태를 `CANCELED`로 바꿉니다. 취소한 뒤 다시 요청하거나 다른 팀원에게 위임할 수 있습니다.
- 수락, 거절, 취소가 겹쳐도 한 번만 처리합니다.

## 받은 위임하고 나가기 요청 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/host-transfers/received` |
| 설명 | 이 팀방에서 내가 수락하거나 거절할 위임하고 나가기 요청을 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/host-transfers/received HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 위임 요청 식별자. 수락·거절할 때 사용 |
| `fromUserId` | `integer` | 예 | 요청한 방장 |
| `fromUserName` | `string` | 예 | 요청한 방장 이름 |
| `createdAt` | `string` | 예 | 요청 시각 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 7,
    "fromUserId": 10,
    "fromUserName": "유니",
    "createdAt": "2027-01-05T14:00:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 내가 위임받는 사람인 대기 중(`PENDING`) 요청만 조회합니다. 다른 팀원에게 온 요청은 보여주지 않습니다.
- 대기 중인 요청은 팀방마다 하나뿐이므로 배열이 아닌 객체로 응답합니다. 요청이 없으면 `200`과 함께 공통 응답의 `data`를 `null`로 보냅니다.

## 위임하고 나가기 수락 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/host-transfers/{requestId}/accept` |
| 설명 | 나에게 온 위임하고 나가기 요청을 수락합니다. |
| 인증 · 권한 | 위임받는 팀원 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `requestId` | `integer` | 예 | 위임 요청 식별자. 받은 요청 조회에서 확인 |

```http
POST /api/v1/team-rooms/3/host-transfers/7/accept HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 위임 요청 식별자 |
| `status` | `string` | 예 | `ACCEPTED` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 7,
    "status": "ACCEPTED"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TRANSFER_TARGET` | 팀원이지만 위임받는 사람이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `HOST_TRANSFER_NOT_FOUND` | 이 팀방의 요청이 아니거나 없음 |
| `409` | `HOST_TRANSFER_ALREADY_HANDLED` | 이미 수락·거절·취소된 요청 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 대상은 `HOST`, 기존 방장은 `LEFT`가 되고, 기존 방장이 완료하지 않은 역할의 담당자를 비웁니다. 한 번에 성공하거나 모두 취소합니다.
- 채팅에 기존 방장이 나갔다는 시스템 메시지를 남깁니다.
- 수락, 거절, 취소가 겹쳐도 한 번만 처리합니다.

## 위임하고 나가기 거절 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-005` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/host-transfers/{requestId}/decline` |
| 설명 | 나에게 온 위임하고 나가기 요청을 거절합니다. |
| 인증 · 권한 | 위임받는 팀원 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `requestId` | `integer` | 예 | 위임 요청 식별자. 받은 요청 조회에서 확인 |

```http
POST /api/v1/team-rooms/3/host-transfers/7/decline HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `requestId` | `integer` | 예 | 위임 요청 식별자 |
| `status` | `string` | 예 | `DECLINED` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "requestId": 7,
    "status": "DECLINED"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TRANSFER_TARGET` | 팀원이지만 위임받는 사람이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `HOST_TRANSFER_NOT_FOUND` | 이 팀방의 요청이 아니거나 없음 |
| `409` | `HOST_TRANSFER_ALREADY_HANDLED` | 이미 수락·거절·취소된 요청 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 방장과 팀원 상태는 그대로입니다. 방장은 다시 요청하거나 다른 팀원에게 위임할 수 있습니다.
- 수락, 거절, 취소가 겹쳐도 한 번만 처리합니다.
- 미결 사항: 거절했을 때 기존 방장에게 보낼 알림 종류 ([#4](https://github.com/Leets-Official/UNIPIE-BE/issues/4)).

## 팀원 강퇴 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-006` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/members/{userId}` |
| 설명 | 팀원을 팀방에서 내보냅니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `userId` | `integer` | 예 | 강퇴할 팀원. 본인은 불가 |

```http
DELETE /api/v1/team-rooms/3/members/11 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 방장이 자기 자신을 강퇴 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `TEAM_MEMBER_NOT_FOUND` | 대상이 현재 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 팀원 상태를 `KICKED`로 바꾸고 나간 시각을 기록하며, 완료하지 않은 역할의 담당자를 비웁니다. 한 번에 성공하거나 모두 취소합니다.
- 강퇴되는 팀원이 보낸 대기 중인 나가기 요청도 같은 트랜잭션에서 `CANCELED`로 바꿉니다.
- 강퇴되는 팀원이 대기 중인 위임하고 나가기 요청의 대상이면, 그 요청도 같은 트랜잭션에서 `CANCELED`로 바꿉니다.
- 강퇴된 사람에게 `MEMBER_KICKED` 알림과 푸시를 보냅니다. 작성한 글과 메시지는 유지합니다.
- 강퇴된 사람도 초대 코드로 다시 참여할 수 있습니다.

## 팀원 연락처 열람 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-007` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/members/{userId}/contact-views` |
| 설명 | 팀원의 연락처를 열람하고, 열람 사실을 대상에게 알립니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `userId` | `integer` | 예 | 연락처를 볼 팀원 |

```http
POST /api/v1/team-rooms/3/members/11/contact-views HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `userId` | `integer` | 예 | 사용자 식별자 |
| `name` | `string` | 예 | 이름 |
| `contactPhone` | `string` | 아니요 | 연락처. 없으면 `null` |
| `viewedAt` | `string` | 예 | 열람 시각 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "userId": 11,
    "name": "유니",
    "contactPhone": "01000000000",
    "viewedAt": "2027-01-05T14:00:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `TEAM_MEMBER_NOT_FOUND` | 대상이 현재 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 열람 기록과 알림을 남기는 요청이므로 `GET`이 아닌 `POST`를 사용합니다.
- 호출할 때마다 열람 기록을 저장하고 대상에게 `CONTACT_VIEWED` 알림과 푸시를 보냅니다. 이 알림은 끌 수 없고, 전화번호는 알림에 넣지 않습니다.
- 열람 기록은 팀방이 종료되면 삭제합니다.
- 미결 사항: UI에는 팀원이 방장의 연락처를 열람하는 화면이 있지만 IA는 방장 전용입니다. IA를 따랐으며, 팀원에게도 허용할지 기획에서 정합니다.

## 팀방 삭제 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-SET-008` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}` |
| 설명 | 방장 혼자 남은 팀방을 완전히 삭제합니다. |
| 인증 · 권한 | 해당 팀방의 방장 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
DELETE /api/v1/team-rooms/3 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_HAS_MEMBERS` | 다른 팀원이 남아 있음 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 팀방을 잠근 뒤 인원을 다시 확인합니다. 삭제하는 동안 새 팀원이 참여할 수 없습니다.
- 채팅, 게시글, 파일(스토리지 포함)을 바로 완전 삭제하며 되돌릴 수 없습니다. 초대 코드도 만료됩니다.
- 미결 사항: 방장 혼자 남은 팀방이 종료된 뒤에도 직접 삭제할 수 있게 할지. 기획에 직접 적힌 내용은 없고, 종료된 팀방의 쓰기 요청을 모두 막는다는 규칙을 따라 `409`로 거부합니다.
