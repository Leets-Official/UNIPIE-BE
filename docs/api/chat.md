# 채팅

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다. `201 Created` 응답의 `code`는 `RESOURCE_CREATED`입니다. WebSocket 메시지는 공통 응답으로 감싸지 않습니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 채팅 | 실시간 팀 채팅 (1:1 채팅은 MVP 제외) | `F-CHT-001` |
| 팀방 | 채팅 | 채팅 파일 전송 | `F-CHT-002` |
| 팀방 | 채팅 | 안 읽은 메시지 배지 | `F-CHT-003` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다.

## 공통 규칙

- 메시지 보내기·받기는 WebSocket, 지난 메시지 조회와 읽음 처리는 REST로 합니다.
- 팀원이 아니면(나감·강퇴 포함) 대상이 없는 것처럼 `TEAM_ROOM_NOT_FOUND`로 응답합니다.
- 팀방이 종료(마감일 + 7일)되면 조회와 읽음 처리만 되고, 메시지와 파일 전송은 `TEAM_ROOM_CLOSED`로 거부합니다.
- 시각은 `2027-01-05T14:00:00+09:00` 형식입니다.
- 읽음 표시, 메시지 수정·삭제, @멘션, 1:1 채팅은 MVP에서 제외합니다.

파일을 보내는 순서는 **업로드 URL 발급 → 스토리지에 업로드 → 업로드 완료 처리 → `FILE` 메시지 전송**입니다.

- 미결 사항: 업로드 완료 처리와 다운로드 URL 발급은 게시판과 함께 쓰는 API라서 이 문서에서 뺐습니다. 담당을 게시판 담당자와 정합니다. 두 API가 없으면 `F-CHT-002`를 완성할 수 없습니다.

### 메시지 형식

실시간 수신과 이전 메시지 조회가 같은 형식을 사용합니다.

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `messageId` | `integer` | 예 | 메시지 식별자 |
| `type` | `string` | 예 | `TEXT`, `FILE`, `SYSTEM` |
| `content` | `string` | 예 | 본문. `FILE`이면 파일 이름 |
| `file` | `object` | 아니요 | `fileId`, `originalName`, `contentType`, `sizeBytes`. `FILE`이 아니면 `null` |
| `sender` | `object` | 아니요 | `userId`, `name`, `left`(나간 팀원인지). `SYSTEM`이면 `null` |
| `createdAt` | `string` | 예 | 저장 시각 |

## 채팅 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CHT-001`, `F-CHT-003` |
| Method · Path | `GET /api/v1/me/team-chats` |
| 설명 | 참여 중인 팀방의 채팅과 마지막 메시지, 안 읽은 메시지 수를 조회합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

요청 본문과 경로·쿼리 파라미터가 없습니다.

```http
GET /api/v1/me/team-chats HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `teamChats` | `array` | 예 | 참여 중인 팀방의 채팅. 없으면 빈 배열 |
| `teamChats[].teamRoomId` | `integer` | 예 | 팀방 식별자 |
| `teamChats[].name` | `string` | 예 | 팀방 이름 |
| `teamChats[].status` | `string` | 예 | `ACTIVE` 또는 `ENDED`. `ENDED`면 읽기 전용 |
| `teamChats[].memberCount` | `integer` | 예 | 현재 팀원 수 |
| `teamChats[].unreadCount` | `integer` | 예 | 안 읽은 메시지 수 |
| `teamChats[].lastMessage` | `object` | 아니요 | 마지막 메시지. [메시지 형식](#메시지-형식)에서 `file`을 뺀 값이며, 없으면 `null` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "teamChats": [
      {
        "teamRoomId": 3,
        "name": "OO 공모전",
        "status": "ACTIVE",
        "memberCount": 4,
        "unreadCount": 3,
        "lastMessage": {
          "messageId": 101,
          "type": "TEXT",
          "content": "안녕하세요",
          "sender": { "userId": 11, "name": "유니", "left": false },
          "createdAt": "2027-01-05T14:00:00+09:00"
        }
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

- 팀방을 만들면 팀 채팅이 자동으로 생기므로, 메시지가 없는 팀방도 포함합니다.
- 마지막 메시지가 최근인 순서로 정렬하고, 메시지가 없는 팀방은 뒤에 둡니다. (확인 필요)
- 목록 조회만으로는 읽음 처리하지 않습니다.

## 실시간 채팅 (WebSocket)

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CHT-001`, `F-CHT-002`, `F-CHT-003` |
| Method · Path | `WebSocket /ws` (STOMP) |
| 설명 | 팀방의 메시지를 실시간으로 주고받습니다. |
| 인증 · 권한 | 해당 팀방의 팀원. STOMP `CONNECT` 헤더에 `Authorization: Bearer <access-token>` |

| 동작 | STOMP 경로 | 설명 |
| --- | --- | --- |
| 구독 | `/topic/team-rooms/{teamRoomId}` | 팀방의 새 메시지 수신. 팀원이 아니면 거부 |
| 전송 | `/app/team-rooms/{teamRoomId}/messages` | 메시지 보내기 |
| 오류 수신 | `/user/queue/errors` | 내 요청의 실패 수신 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `type` | `string` | 예 | `TEXT` 또는 `FILE`. `SYSTEM`은 서버만 보냄 |
| Body | `content` | `string` | 조건부 | `TEXT`이면 필수. 1~1,000자, 공백만은 불가 |
| Body | `fileId` | `integer` | 조건부 | `FILE`이면 필수. 업로드가 끝난 채팅 파일, 메시지당 1개 |
| Body | `clientMessageId` | `string` | 예 | 프론트엔드가 만든 겹치지 않는 식별자(UUID 권장), 최대 36자. 다시 보낼 때는 같은 값 사용 |

```json
{
  "type": "TEXT",
  "content": "안녕하세요",
  "clientMessageId": "c-7f3a"
}
```

### 성공 응답

보낸 사람을 포함해 구독 중인 팀원 모두에게 [메시지 형식](#메시지-형식)에 `clientMessageId`를 더해 보냅니다. `SYSTEM` 메시지의 `clientMessageId`는 `null`입니다.

```json
{
  "messageId": 101,
  "clientMessageId": "c-8b21",
  "type": "FILE",
  "content": "조사.pdf",
  "file": {
    "fileId": 31,
    "originalName": "조사.pdf",
    "contentType": "application/pdf",
    "sizeBytes": 1048576
  },
  "sender": { "userId": 11, "name": "유니", "left": false },
  "createdAt": "2027-01-05T14:00:00+09:00"
}
```

### 오류 응답

전송 실패는 HTTP 상태 없이 `code`, `message`, `clientMessageId`를 `/user/queue/errors`로 보냅니다.

```json
{
  "code": "TEAM_ROOM_CLOSED",
  "message": "종료된 팀방입니다.",
  "clientMessageId": "c-7f3a"
}
```

| 오류 코드 | 발생 조건 |
| --- | --- |
| `UNAUTHENTICATED` | 연결할 때 유효한 인증 정보가 없음. 연결을 거부 |
| `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `INVALID_INPUT_VALUE` | 메시지가 비었거나 1,000자 초과, 필수 입력 누락 |
| `FILE_NOT_READY` | 파일이 없거나 업로드가 끝나지 않음 |

### 동작 규칙

- 메시지를 저장한 뒤 전달합니다. 보낸 사람의 마지막 읽은 메시지도 새 메시지로 올려, 내 메시지는 안 읽은 수에 넣지 않습니다.
- 나가기 승인, 회의 투표 시작·확정 때 서버가 `SYSTEM` 메시지를 남깁니다.
- 나가거나 강퇴된 사람에게는 이미 연 구독으로도 새 메시지를 보내지 않습니다.
- 보낸 사람을 뺀 팀원에게 푸시를 보냅니다. 채팅 푸시를 끈 사람에게는 보내지 않습니다. 해당 채팅창을 보고 있는 기기에서는 프론트엔드가 푸시를 표시하지 않습니다. 같은 팀방의 푸시는 최신 1개로 덮어씁니다.
- 푸시 내용은 `[팀방 이름] 보낸 사람: 미리보기`이며 미리보기는 50자까지이고 넘으면 `…`로 줄입니다. 채팅 알림은 알림함에 저장하지 않습니다.
- 안 읽은 메시지 배지는 채팅 목록 조회의 `unreadCount`로 시작하고, 새 메시지를 받으면 프론트엔드가 올립니다. 100 이상은 `99+`로 표시합니다.
- 연결이 끊기면 다시 연결한 뒤, 이전 메시지 조회 API의 `after`로 놓친 메시지를 채웁니다.
- `clientMessageId`는 메시지와 함께 DB에 저장합니다. 같은 사람이 같은 값으로 다시 보내면 새로 저장하거나 푸시를 보내지 않고, 이미 저장된 메시지를 팀방 구독 경로로 다시 보냅니다.
- 프론트엔드는 [다시 보내기]를 할 때 처음과 같은 `clientMessageId`를 쓰고, 같은 `messageId`를 여러 번 받으면 한 번만 표시합니다.
- 미결 사항: `SYSTEM` 메시지를 안 읽은 메시지 수에 넣을지. 빼면 서버의 `unreadCount`와 프론트엔드의 배지 증가에서 모두 제외해야 합니다.
- 미결 사항: `SYSTEM` 메시지도 푸시로 보낼지. 기획에는 새 메시지를 푸시로 알린다고만 되어 있습니다.
- 미결 사항: 나가기 안내를 채팅에 남길지. 기획에는 "팀방에" 안내가 남는다고만 되어 있어, 이 문서는 채팅으로 해석했습니다.
- 미결 사항: 강퇴, 방장 위임, 새 팀원 참여 때도 `SYSTEM` 메시지를 남길지. 기획에 내용이 없어 지금은 남기지 않습니다.
- 미결 사항: 회의 `SYSTEM` 메시지의 [참여하기] 버튼에 `pollId`가 필요합니다. 메시지에 대상 식별자를 추가할지 정합니다.

## 이전 메시지 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CHT-001` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/messages` |
| 설명 | 지난 메시지나 재연결 때 놓친 메시지를 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Query | `before` | `integer` | 아니요 | 이 `messageId`보다 이전 메시지. `after`와 함께 쓸 수 없음 |
| Query | `after` | `integer` | 아니요 | 이 `messageId`보다 이후 메시지. `before`와 함께 쓸 수 없음 |
| Query | `size` | `integer` | 아니요 | 기본 100, 1~100 |

```http
GET /api/v1/team-rooms/3/messages?before=901&size=100 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `messages` | `array` | 예 | [메시지 형식](#메시지-형식)의 목록. 오래된 순, 없으면 빈 배열 |
| `hasMore` | `boolean` | 예 | 조회한 방향으로 메시지가 더 있는지 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "messages": [
      {
        "messageId": 801,
        "type": "TEXT",
        "content": "안녕하세요",
        "file": null,
        "sender": { "userId": 11, "name": "유니", "left": false },
        "createdAt": "2027-01-05T14:00:00+09:00"
      }
    ],
    "hasMore": true
  }
}
```

`messages`는 예시로 한 개만 적었습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `before`와 `after`를 함께 보냄, `size`가 허용 범위를 벗어남 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- `before`와 `after`가 모두 없으면 최신 메시지부터 `size`개를 조회합니다.
- 위로 스크롤할 때는 `messages[0].messageId`를 `before`로 보내 더 이전 메시지를 조회합니다.
- 다시 연결했을 때는 `after`로 놓친 메시지를 조회합니다. 그 메시지 바로 다음부터 `size`개를 조회하며, `hasMore`가 `true`면 받은 목록의 마지막 `messageId`를 `after`로 보내 `false`가 될 때까지 이어서 조회합니다.
- 종료된 팀방도 조회할 수 있습니다.

## 채팅 읽음 처리 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CHT-003` |
| Method · Path | `PUT /api/v1/team-rooms/{teamRoomId}/messages/read` |
| 설명 | 마지막으로 읽은 메시지를 저장해 안 읽은 메시지 배지를 갱신합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `lastMessageId` | `integer` | 예 | 화면에 보인 마지막 메시지 |

```http
PUT /api/v1/team-rooms/3/messages/read HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "lastMessageId": 101
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `lastMessageId`가 없거나 타입이 올바르지 않음 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `MESSAGE_NOT_FOUND` | 이 팀방의 메시지가 아님 |

### 동작 규칙

- 저장된 값보다 이전 메시지를 보내면 바꾸지 않고 성공으로 응답합니다.
- 안 읽은 수는 마지막으로 읽은 메시지 이후의 메시지 수입니다.
- 채팅창을 열 때와 열려 있는 동안 새 메시지를 받을 때 호출합니다.
- 종료된 팀방에서도 읽음 처리를 할 수 있습니다. 막으면 남은 배지를 지울 수 없습니다.

## 채팅 파일 업로드 URL 발급 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-CHT-002` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/files/presign` |
| 설명 | 채팅 파일을 스토리지에 직접 올릴 수 있는 짧은 유효시간의 URL을 발급합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `source` | `string` | 예 | 채팅은 `CHAT` |
| Body | `fileName` | `string` | 예 | 확장자를 포함한 원래 파일 이름 |
| Body | `contentType` | `string` | 예 | MIME 타입 |
| Body | `sizeBytes` | `integer` | 예 | 파일 크기. 최대 20MB |

```http
POST /api/v1/team-rooms/3/files/presign HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "source": "CHAT",
  "fileName": "조사.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 1048576
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `fileId` | `integer` | 예 | 파일 식별자 |
| `uploadUrl` | `string` | 예 | 파일을 `PUT`으로 올릴 주소 |
| `expiresAt` | `string` | 예 | 주소 만료 시각 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "fileId": 31,
    "uploadUrl": "https://storage.example.com/...",
    "expiresAt": "2027-01-05T14:10:00+09:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 타입 오류 |
| `400` | `UNSUPPORTED_FILE_TYPE` | 허용하지 않는 파일 형식 |
| `400` | `FILE_TOO_LARGE` | 파일이 20MB를 초과함 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_STORAGE_EXCEEDED` | 팀방 총용량 1GB를 초과함 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- PDF, HWP, JPG, JPEG, PNG만 허용합니다. 총용량 1GB는 게시판 파일과 함께 계산합니다.
- 파일은 `PENDING` 상태로 저장합니다. 1시간 안에 업로드를 완료하지 않으면 삭제합니다.
- 미결 사항: 게시판과 같은 API를 `source`로 구분해 쓸지 게시판 담당자와 정합니다.
