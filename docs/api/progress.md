# 팀원별 진행 현황

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다. `201 Created` 응답의 `code`는 `RESOURCE_CREATED`입니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 팀원별 진행 현황 | 역할·기한 작성·배정 | `F-PRG-001` |
| 팀방 | 팀원별 진행 현황 | 진행 현황 조회 | `F-PRG-002` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 백엔드 기능 명세의 `F-PRG-003`(상태 계산), `F-PRG-004`(역할 권한)도 이 문서에서 다룹니다.

## 공통 규칙

- 팀원이 아니면(나감·강퇴 포함) 대상이 없는 것처럼 `404 TEAM_ROOM_NOT_FOUND`로 응답합니다.
- 오류는 **입력 형식 → 팀원 여부 → 대상이 이 팀방에 있는지 → 권한 → 팀방 종료 여부 → 나머지** 순서로 확인합니다.
- 팀방이 종료(활동 마감일 + 7일)되면 조회만 되고, 변경 요청은 `409 TEAM_ROOM_CLOSED`로 거부합니다.
- 날짜는 `2027-01-05` 형식입니다. 역할 마감일은 시각 없이 날짜만 있습니다.
- 방장은 `HOST`, 팀원은 `MEMBER`입니다.

### 권한

| 행동 | 방장 | 팀원 |
| --- | --- | --- |
| 조회 | 전체 | 전체 |
| 역할 작성 | 모든 팀원의 역할 | 본인 역할만 |
| 제목·설명 수정 | 모든 역할 | 본인 역할만 |
| 시작일·마감일·담당자 수정 | 가능 | 불가 |
| 역할 삭제 | 모든 역할 | 본인 역할만 |
| 진행 중으로 앞당기기 | 본인 역할만 | 본인 역할만 |

"본인 역할"은 내가 담당자인 역할입니다. 담당자가 "없음"인 역할은 방장만 수정·삭제할 수 있습니다.

### 상태

상태는 저장하지 않고 조회할 때 위에서부터 차례로 판단합니다. "오늘"은 한국 날짜입니다.

| 순서 | 조건 | `status` | 화면 |
| --- | --- | --- | --- |
| 1 | 결과물이 있고, 등록한 날짜가 역할 마감일 이하 | `DONE` | 완료 |
| 2 | 결과물이 있고, 등록한 날짜가 역할 마감일보다 늦음 | `LATE_DONE` | 지각 완료 |
| 3 | 오늘이 역할 마감일보다 늦음 | `OVERDUE` | 마감 지남 |
| 4 | 앞당긴 기록이 있거나, 오늘이 시작일 이후(시작일 포함) | `IN_PROGRESS` | 진행 중 |
| 5 | 나머지 | `NOT_STARTED` | 시작 전 |

- 마감일 당일까지는 마감 지남이 아닙니다. 당일 밤에 결과물을 등록해도 완료입니다.
- 결과물 글을 삭제하거나 역할 연결을 해제하면 마감 전은 진행 중, 마감 후는 마감 지남으로 돌아갑니다. 시작일 전이어도 시작 전이 아니라 진행 중이 되도록, 이때 앞당긴 기록을 함께 남깁니다.
- 활동 마감일과 비교할 때는 시각을 빼고 날짜만 봅니다.
- 완료와 지각 완료는 게시판에서 결과물을 등록·교체·해제하거나 결과물 글을 삭제할 때만 바뀝니다([게시판](board.md)). 이 문서의 API로는 바꿀 수 없습니다.
- 마감 지난 역할은 수정·삭제할 수 없습니다. 예외는 역할 수정 API에 적었습니다.

### 역할 카드 형식

조회와 수정이 같은 형식을 사용합니다.

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `roleId` | `integer` | 예 | 역할 식별자 |
| `assigneeId` | `integer` | 아니요 | 담당자. 없으면 `null` |
| `title` | `string` | 예 | 역할 제목 |
| `description` | `string` | 아니요 | 역할 설명. 없으면 `null` |
| `startDate` | `string` | 예 | 시작일 |
| `dueDate` | `string` | 예 | 역할 마감일. D-day는 프론트엔드가 계산 |
| `status` | `string` | 예 | [상태](#상태)의 5개 값 |
| `resultPostId` | `integer` | 아니요 | [결과물 보기]로 이동할 글. 완료 전이면 `null` |

## 진행 현황 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-PRG-002`, `F-PRG-003` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/roles` |
| 설명 | 팀방의 모든 역할을 팀원별로 묶어 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |

```http
GET /api/v1/team-rooms/3/roles HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `members` | `array` | 예 | 현재 팀원 전체와, 완료한 역할이 남아 있는 나간 팀원 |
| `members[].userId` | `integer` | 예 | 사용자 식별자 |
| `members[].name` | `string` | 아니요 | 이름. 탈퇴해 지워졌으면 `null` |
| `members[].left` | `boolean` | 예 | 나간 팀원인지 |
| `members[].me` | `boolean` | 예 | 나인지 |
| `members[].roles` | `array` | 예 | [역할 카드](#역할-카드-형식) 목록. 없으면 빈 배열("역할 없음" 표시) |
| `unassignedRoles` | `array` | 예 | 담당자가 "없음"인 [역할 카드](#역할-카드-형식) 목록. 없으면 빈 배열 |

아래 예시는 2027-01-05에 조회한 결과입니다.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "members": [
      {
        "userId": 11,
        "name": "파이",
        "left": false,
        "me": true,
        "roles": [
          {
            "roleId": 21,
            "assigneeId": 11,
            "title": "자료 조사",
            "description": "경쟁 서비스 3개 비교",
            "startDate": "2026-12-28",
            "dueDate": "2027-01-03",
            "status": "DONE",
            "resultPostId": 40
          },
          {
            "roleId": 22,
            "assigneeId": 11,
            "title": "발표 자료",
            "description": "10장 이내로 정리",
            "startDate": "2027-01-04",
            "dueDate": "2027-01-08",
            "status": "IN_PROGRESS",
            "resultPostId": null
          }
        ]
      },
      {
        "userId": 10,
        "name": "유니",
        "left": false,
        "me": false,
        "roles": []
      }
    ],
    "unassignedRoles": [
      {
        "roleId": 23,
        "assigneeId": null,
        "title": "설문 정리",
        "description": null,
        "startDate": "2026-12-29",
        "dueDate": "2027-01-04",
        "status": "OVERDUE",
        "resultPostId": null
      }
    ]
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 종료된 팀방도 조회할 수 있습니다.
- 팀원은 나, 방장, 나머지 팀원(참여한 순서), 나간 팀원 순서로 정렬합니다. 역할은 마감일이 빠른 순서, 같으면 먼저 만든 순서입니다.
- 나갔다가 다시 참여한 사람은 현재 팀원으로 한 번만 표시합니다.
- 완료한 역할도 함께 내려줍니다. [완료된 역할 보기] 토글은 프론트엔드가 `status`로 처리합니다.
- 한 번에 모두 내려줍니다. 역할은 팀원이 직접 만드는 만큼만 늘어나고, 팀원별로 묶어 보여 주려면 전체가 필요합니다.
- 담당자가 "없음"인 역할이 있으면 방장에게 재배정을 안내합니다. 안내 화면은 프론트엔드가 `unassignedRoles`로 만듭니다.
- 미결 사항: 정렬 순서는 기획에 없어 임시로 정했습니다. 프론트엔드와 정합니다.

## 역할 작성 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-PRG-001`, `F-PRG-004` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/roles` |
| 설명 | 역할을 만들고 담당자와 기한을 정합니다. |
| 인증 · 권한 | 해당 팀방의 팀원. 방장은 모든 팀원의 역할, 팀원은 본인 역할만 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `title` | `string` | 예 | 1~100자. 공백만은 불가 |
| Body | `description` | `string` | 아니요 | 최대 1,000자. 없으면 생략하거나 `null` |
| Body | `assigneeId` | `integer` | 예 | 담당자의 `userId`. 팀원은 본인만 가능 |
| Body | `startDate` | `string` | 예 | 시작일. 지난 날짜도 가능 |
| Body | `dueDate` | `string` | 예 | 역할 마감일. `startDate` 이후(같은 날 가능), 오늘 이후(오늘 가능), 활동 마감일 이전(같은 날 가능) |

```http
POST /api/v1/team-rooms/3/roles HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "발표 자료",
  "description": "10장 이내로 정리",
  "assigneeId": 11,
  "startDate": "2027-01-04",
  "dueDate": "2027-01-08"
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `roleId` | `integer` | 예 | 만든 역할의 식별자 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "roleId": 22 }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 타입·날짜 형식 오류, 길이 초과, 허용하지 않는 필드, 시작일이 마감일보다 늦음, 마감일이 오늘보다 이전 |
| `400` | `MISSING_REQUEST_BODY` | 본문이 비었거나 JSON이 아님 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`가 숫자가 아님 |
| `400` | `ROLE_DUE_AFTER_ROOM_DEADLINE` | 역할 마감일이 활동 마감일보다 늦음 |
| `400` | `INVALID_ROLE_ASSIGNEE` | 담당자가 현재 팀원이 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 팀원이 다른 사람을 담당자로 지정함 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- `ROLE_DUE_AFTER_ROOM_DEADLINE`이면 화면에 "활동 마감일 전으로 설정해 주세요"를 보여줍니다. 기획의 규칙은 "넘으면 거부"라서 활동 마감일과 같은 날은 허용합니다.
- 시작일이 오늘이거나 지났으면 만들자마자 진행 중입니다.
- 마감일을 지난 날짜로 받으면 만들자마자 마감 지남이 되어 수정도 삭제도 할 수 없으므로 거부합니다. 그래서 활동 마감일이 지난 팀방에서는 종료 전이라도 새 역할을 만들 수 없습니다.
- 담당자가 나가는 처리와 겹치지 않도록, 저장하기 직전에 현재 팀원인지 다시 확인합니다.
- 같은 요청을 두 번 보내면 역할이 두 개 생깁니다. 프론트엔드는 제출 중에 버튼을 막습니다.
- 미결 사항: 팀원이 본인 역할을 만들 때도 날짜를 직접 넣는지. Figma에는 팀원이 기한을 변경할 수 없다고만 적혀 있습니다. 지금은 방장과 팀원 모두 넣습니다. 방장만 넣기로 하면 `startDate`, `dueDate`의 필수 여부와 ERD가 바뀝니다.
- 미결 사항: Figma의 역할 추가 화면에는 시작일과 설명 칸이 없고 진행 상태 칸이 있습니다. 기획과 Figma의 기능 ID 추적표에 맞춰 시작일을 받고 상태는 자동으로 계산합니다. 화면을 어떻게 맞출지 디자인과 정합니다.
- 미결 사항: 제목 100자, 설명 1,000자 제한은 기획에 없어 임시로 정했습니다.

## 역할 수정 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-PRG-001`, `F-PRG-004` |
| Method · Path | `PATCH /api/v1/team-rooms/{teamRoomId}/roles/{roleId}` |
| 설명 | 역할의 제목, 설명, 기한, 담당자를 수정합니다. |
| 인증 · 권한 | 방장은 모든 역할의 모든 필드. 팀원은 본인 역할의 `title`, `description`만 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `roleId` | `integer` | 예 | 역할 식별자 |
| Body | `title` | `string` | 아니요 | 1~100자. 공백만은 불가 |
| Body | `description` | `string` | 아니요 | 최대 1,000자. `null`이면 설명을 지움 |
| Body | `assigneeId` | `integer` | 아니요 | 새 담당자. 방장만 |
| Body | `startDate` | `string` | 아니요 | 방장만 |
| Body | `dueDate` | `string` | 아니요 | 방장만. 작성할 때와 같은 조건 |

```http
PATCH /api/v1/team-rooms/3/roles/22 HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "발표 자료 만들기",
  "dueDate": "2027-01-09"
}
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

`data`는 수정한 뒤의 [역할 카드](#역할-카드-형식)입니다. 날짜를 바꾸면 상태도 달라질 수 있어 함께 돌려줍니다.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "roleId": 22,
    "assigneeId": 11,
    "title": "발표 자료 만들기",
    "description": "10장 이내로 정리",
    "startDate": "2027-01-04",
    "dueDate": "2027-01-09",
    "status": "IN_PROGRESS",
    "resultPostId": null
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 타입·날짜 형식 오류, 길이 초과, 허용하지 않는 필드, `description` 외의 필드에 `null`, 시작일이 마감일보다 늦음, 미완료 역할의 마감일을 오늘보다 이전으로 바꿈 |
| `400` | `MISSING_REQUEST_BODY` | 본문이 비었거나 JSON이 아님 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`나 `roleId`가 숫자가 아님 |
| `400` | `ROLE_DUE_AFTER_ROOM_DEADLINE` | 역할 마감일이 활동 마감일보다 늦음 |
| `400` | `INVALID_ROLE_ASSIGNEE` | 새 담당자가 현재 팀원이 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_ROLE_ASSIGNEE` | 방장이 아닌 팀원이 다른 사람이나 담당자 없는 역할을 수정함 |
| `403` | `NOT_TEAM_ROOM_HOST` | 팀원이 본인 역할의 `assigneeId`, `startDate`, `dueDate`를 보냄 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `ROLE_NOT_FOUND` | 역할이 없거나 이 팀방의 역할이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `ROLE_LOCKED` | 마감 지난 역할. 아래의 담당자 예외는 제외 |
| `409` | `ROLE_COMPLETION_CONFLICT` | 완료와 지각 완료가 서로 바뀌는 마감일 |

### 동작 규칙

- 요청에 담긴 필드만 수정하고, 생략한 필드는 그대로 둡니다. 빈 객체는 아무것도 바꾸지 않습니다. 하나라도 검증에 실패하면 아무것도 바꾸지 않습니다.
- 날짜를 하나만 보내면 저장된 다른 날짜와 비교해 검사합니다.
- **마감 지난 역할의 예외:** 담당자가 "없음"이면 방장이 `assigneeId`만 보내 다시 정할 수 있습니다. 다른 필드를 함께 보내면 `ROLE_LOCKED`입니다. 다시 정해도 상태는 마감 지남이고, 새 담당자가 결과물을 등록하면 지각 완료가 됩니다.
- **완료한 역할의 마감일:** 결과물을 1월 3일에 등록했고 마감일이 1월 3일이면 `DONE`입니다. 마감일을 1월 2일로 바꾸면 `LATE_DONE`이 되므로 거부합니다. 1월 5일로 바꾸는 것은 `DONE` 그대로라 허용합니다.
- 앞당긴 기록이 있는 역할은 시작일을 뒤로 바꿔도 진행 중입니다. 앞당기지 않은 역할은 시작일을 내일 이후로 바꾸면 시작 전으로 돌아갑니다.
- 담당자를 `null`로 비울 수 없습니다. "없음"은 담당자가 나갔을 때만 생깁니다.
- 완료한 역할의 담당자도 방장이 바꿀 수 있습니다. 기획은 마감 지난 역할의 수정만 막습니다. 결과물 글의 작성자는 바뀌지 않습니다.
- 수정하는 동안 결과물 등록이나 다른 수정이 겹치면 하나씩 처리하고, 뒤의 요청은 바뀐 상태를 기준으로 다시 검사합니다.
- 미결 사항: 담당자가 "없음"이고 마감이 지난 역할의 재배정, 완료한 역할의 마감일·담당자 변경은 기획에 없어 임시로 정했습니다.

## 역할 삭제 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-PRG-001`, `F-PRG-004` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/roles/{roleId}` |
| 설명 | 역할을 삭제합니다. 역할로 올린 글은 남습니다. |
| 인증 · 권한 | 방장은 모든 역할, 팀원은 본인 역할만 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `roleId` | `integer` | 예 | 역할 식별자 |

```http
DELETE /api/v1/team-rooms/3/roles/22 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`나 `roleId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_ROLE_ASSIGNEE` | 방장이 아닌 팀원이 다른 사람이나 담당자 없는 역할을 삭제함 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `ROLE_NOT_FOUND` | 역할이 없거나 이 팀방의 역할이 아님. 이미 삭제한 경우 포함 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `ROLE_LOCKED` | 마감 지난 역할 |

### 동작 규칙

- `ROLE_LOCKED`면 화면에 "마감이 지난 역할은 삭제할 수 없어요"를 보여줍니다. 담당자가 "없음"이어도 마감이 지났으면 삭제할 수 없습니다.
- 완료와 지각 완료 역할은 삭제할 수 있습니다. 기획은 마감이 지난 미완료 역할의 삭제만 막습니다.
- 이 역할로 올린 글과 첨부 파일은 남고, 글의 역할 태그만 사라집니다. 결과물이었던 글은 일반 글이 됩니다. 한 번에 성공하거나 모두 취소합니다.
- 미결 사항: 역할을 삭제해도 그 역할로 올린 글을 남길지. 기획에 없어 남기는 것으로 정했습니다.

## 진행 중으로 앞당기기 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-PRG-003` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/roles/{roleId}/start` |
| 설명 | 시작일 전에 역할을 진행 중으로 바꿉니다. |
| 인증 · 권한 | 역할의 담당자 본인. 방장도 본인 역할만 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `roleId` | `integer` | 예 | 역할 식별자 |

```http
POST /api/v1/team-rooms/3/roles/22/start HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `roleId` | `integer` | 예 | 역할 식별자 |
| `status` | `string` | 예 | `IN_PROGRESS` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "roleId": 22,
    "status": "IN_PROGRESS"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`나 `roleId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_ROLE_ASSIGNEE` | 담당자 본인이 아님. 방장이어도 같음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `ROLE_NOT_FOUND` | 역할이 없거나 이 팀방의 역할이 아님 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `ROLE_ALREADY_COMPLETED` | 완료 또는 지각 완료 |
| `409` | `ROLE_LOCKED` | 마감 지난 역할 |

### 동작 규칙

- 시작 전이면 진행 중으로 바꿉니다. 시작일과 마감일은 바뀌지 않습니다.
- 이미 진행 중이면 아무것도 바꾸지 않고 성공으로 응답합니다. 두 번 눌러도 결과가 같습니다.
- 다시 시작 전으로 되돌리는 기능은 없습니다. 기획에 앞당기기만 있습니다.
