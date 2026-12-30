# 게시판

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다. `201 Created` 응답의 `code`는 `RESOURCE_CREATED`입니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 게시판 | 게시글 작성·수정·삭제 | `F-BRD-001` |
| 팀방 | 게시판 | 공지 고정 | `F-BRD-002` |
| 팀방 | 게시판 | 파일 첨부 | `F-BRD-003` |
| 팀방 | 게시판 | 역할 선택·결과물로 등록 | `F-BRD-004` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 백엔드 기능 명세의 `F-BRD-005`(게시글·파일 처리), `F-BRD-006`(파일 접근 권한)도 이 문서에서 다룹니다. 채팅과 함께 쓰는 파일 API도 이 문서에 있습니다.

## 공통 규칙

- 팀원이 아니면(나감·강퇴 포함) 대상이 없는 것처럼 `404 TEAM_ROOM_NOT_FOUND`로 응답합니다.
- 오류는 **입력 형식 → 팀원 여부 → 대상이 이 팀방에 있는지 → 권한 → 팀방 종료 여부 → 나머지** 순서로 확인합니다.
- 팀방이 종료(활동 마감일 + 7일)되면 조회만 되고, 변경 요청은 `409 TEAM_ROOM_CLOSED`로 거부합니다. 게시판과 채팅 파일의 다운로드도 거부합니다.
- 시각은 `2027-01-05T14:00:00+09:00` 형식입니다.
- 방장은 `HOST`, 팀원은 `MEMBER`입니다.

### 권한

| 행동 | 방장 | 팀원 |
| --- | --- | --- |
| 글 목록·상세 조회 | 전체 | 전체 |
| 글 작성 | 가능 | 가능 |
| 공지 고정·해제 | 본인 글만 | 불가 |
| 글 수정·삭제 | 본인 글만 | 본인 글만 |
| 역할 선택(결과물 등록) | 내가 담당자인 역할만 | 내가 담당자인 역할만 |

방장도 다른 사람의 글은 수정하거나 삭제할 수 없습니다. 나간 팀원의 글은 남고, 아무도 수정하거나 삭제할 수 없습니다.

### 결과물

- 결과물은 첨부 파일이 아니라 글입니다. 역할 1개당 결과물은 1개입니다.
- 글에서 역할을 고르면 그 글이 바로 역할의 결과물이 됩니다. 결과물로 등록할지 따로 고르지 않습니다.
- 결과물로 등록한 날짜가 역할 마감일 이하면 완료(`DONE`), 늦으면 지각 완료(`LATE_DONE`)입니다. 날짜는 한국 날짜입니다.
- 이미 결과물이 있으면 새 글로 교체합니다. 완료 날짜도 새 글을 등록한 날짜로 바뀝니다. 이전 글은 역할이 표시된 일반 글로 남습니다.
- 마감 전에 완료한 역할의 결과물을 마감 후에 다른 글로 교체하면 지각 완료가 됩니다.
- 결과물이 아니게 되면 역할은 마감 전이면 진행 중, 마감 후면 마감 지남으로 돌아갑니다. 시작일 전이어도 진행 중이 되도록 앞당긴 기록을 함께 남깁니다. 이전 결과물로 되돌리지 않습니다.

### 공지

- 고정 공지는 팀방당 1개입니다. 새 공지를 고정하면 기존 고정은 풀리고, 그 글은 일반 글로 남습니다.
- 방장만 고정하거나 해제할 수 있습니다.
- 글이 새로 고정될 때 작성자를 뺀 팀원 전체에게 `NOTICE_CREATED` 알림을 보냅니다.

### 사람 형식

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `userId` | `integer` | 예 | 사용자 식별자 |
| `name` | `string` | 아니요 | 이름. 탈퇴해 지워졌으면 `null` |
| `left` | `boolean` | 예 | 나간 팀원인지. `true`면 화면에 "(나간 팀원)"을 표시 |

### 글 요약 형식

글 목록의 `pinnedPost`와 `posts`가 같은 형식을 사용합니다.

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `postId` | `integer` | 예 | 글 식별자 |
| `title` | `string` | 예 | 제목 |
| `author` | `object` | 예 | 작성자. [사람 형식](#사람-형식) |
| `role` | `object` | 아니요 | 선택한 역할의 `roleId`, `title`. 없으면 `null` |
| `result` | `boolean` | 예 | 지금 그 역할의 결과물인지 |
| `attachmentCount` | `integer` | 예 | 첨부 파일 수 |
| `edited` | `boolean` | 예 | 수정됨 표시 여부 |
| `createdAt` | `string` | 예 | 작성 시각 |

### 파일 업로드 순서

| 순서 | 하는 일 | 확인하는 내용 |
| --- | --- | --- |
| 1 | 업로드 주소 발급 API 호출 | 서버가 팀원 여부, 확장자, 크기, 팀방의 남은 용량을 확인하고 용량을 미리 잡아 둠 |
| 2 | 받은 주소에 파일을 `PUT`으로 올림 | 스토리지가 발급할 때 정한 크기와 형식만 받음 |
| 3 | 업로드 완료 API 호출 | 서버가 스토리지에 파일이 있는지, 실제 크기가 같은지 다시 확인 |
| 4 | 게시판은 글 작성·수정의 `fileIds`에, 채팅은 메시지의 `fileId`에 넣음 | 올린 사람, 업로드 완료 여부, 이미 쓰인 파일인지 확인 |

### 파일 기준

| 항목 | 게시판 (`BOARD`) | 채팅 (`CHAT`) |
| --- | --- | --- |
| 파일당 최대 크기 | 50MB (52,428,800바이트) | 20MB (20,971,520바이트) |
| 허용 확장자 | HWP, HWPX, DOC, DOCX, PPT, PPTX, XLS, XLSX, PDF, JPG, JPEG, PNG | PDF, HWP, JPG, JPEG, PNG |
| 최대 개수 | 글당 5개 | 메시지당 1개 |

- 허용 형식인지는 서버가 `fileName`의 확장자로 확인합니다. 대소문자는 구분하지 않습니다.
- `contentType`은 필수입니다. HWP처럼 브라우저가 형식을 비워 보내는 파일은 프론트엔드가 확장자를 보고 채웁니다. 사용자가 바꿀 수 있는 값이라 허용 여부를 정하는 데는 쓰지 않습니다.
- 0바이트 파일은 막지 않습니다.

### 팀방 용량

- 팀방의 총용량은 1GB(1,073,741,824바이트)입니다. 게시판 파일, 채팅 파일, 올리는 중인 파일을 모두 더합니다.
- 업로드 주소를 줄 때 파일 크기를 더하고, 파일을 취소·삭제하거나 업로드가 실패하면 뺍니다. 같은 파일은 한 번만 뺍니다.
- 두 사람이 동시에 주소를 받아도 1GB를 넘지 않도록 팀방별로 하나씩 계산합니다.

### 주소 유효시간

- 업로드 주소와 다운로드 주소는 모두 5분 동안만 쓸 수 있습니다. 5분 안에 시작한 전송은 끝날 때까지 계속됩니다.
- 주소는 줄 때마다 현재 팀원인지, 팀방이 종료되지 않았는지 확인합니다. 나가거나 강퇴된 뒤에도 이미 받은 주소는 최대 5분 동안 동작합니다.

### 내려받을 수 있는 기간

- 팀방이 종료되기 전까지(활동 마감일 + 7일)만 내려받을 수 있습니다. 종료된 뒤에는 파일 목록만 볼 수 있습니다.
- 내려받는 횟수와 용량은 제한하지 않습니다. 크기와 용량은 올릴 때 확인합니다.

### 파일 정리

- 주소를 발급하고 1시간 안에 완료하지 않은 파일은 매시간 지웁니다. 취소하거나 실패한 파일도 함께 지웁니다.
- 프론트엔드는 글쓰기를 취소하면 업로드 취소 API를 호출합니다.
- 미결 사항: 업로드는 끝났지만 글에 등록하지 않은 게시판 파일을 언제 지울지. 화면에 보이지 않는데 용량을 차지합니다.
- 미결 사항: 팀방이 종료된 뒤 스토리지의 실제 파일을 언제 지울지. 종료 7일 뒤에 파일만 지우고 목록에 필요한 정보는 남기는 것을 제안합니다.

## 글 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-001`, `F-BRD-002` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/posts` |
| 설명 | 고정 공지와 글 목록을 최신순으로 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Query | `cursor` | `integer` | 아니요 | 앞 응답의 `nextCursor`. 없으면 최신 글부터 조회 |
| Query | `size` | `integer` | 아니요 | 기본 20, 1~50 |

```http
GET /api/v1/team-rooms/3/posts?size=20 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `pinnedPost` | `object` | 아니요 | 고정 공지. [글 요약 형식](#글-요약-형식). 고정 공지가 없거나 `cursor`를 보냈으면 `null` |
| `posts` | `array` | 예 | 고정 공지를 뺀 [글 요약](#글-요약-형식) 목록. 없으면 빈 배열 |
| `nextCursor` | `integer` | 아니요 | 다음 목록이 없으면 `null` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "pinnedPost": {
      "postId": 38,
      "title": "발표 순서 안내",
      "author": { "userId": 10, "name": "유니", "left": false },
      "role": null,
      "result": false,
      "attachmentCount": 0,
      "edited": false,
      "createdAt": "2027-01-01T10:00:00+09:00"
    },
    "posts": [
      {
        "postId": 40,
        "title": "경쟁 서비스 조사 결과",
        "author": { "userId": 11, "name": "파이", "left": false },
        "role": { "roleId": 21, "title": "자료 조사" },
        "result": true,
        "attachmentCount": 1,
        "edited": true,
        "createdAt": "2027-01-02T14:00:00+09:00"
      }
    ],
    "nextCursor": null
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `cursor`나 `size`가 허용 범위를 벗어남 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `cursor`, `size`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |

### 동작 규칙

- 나중에 등록한 글이 먼저 나옵니다. `nextCursor`는 이번 목록 마지막 글의 `postId`이고, 다음에는 그보다 먼저 등록한 글을 조회합니다. 그래서 중간에 새 글이 올라와도 같은 글이 두 번 나오지 않습니다.
- 고정 공지는 첫 조회의 `pinnedPost`에만 나오고 `posts`에는 어느 쪽에서도 나오지 않습니다.
- 조회하는 도중에 고정 공지가 바뀌면 고정이 풀린 글이 목록에서 빠져 보일 수 있습니다. 처음부터 다시 조회하면 나옵니다.
- 종료된 팀방도 조회할 수 있습니다.
- 미결 사항: [공지] 탭에 지금 고정된 공지 1개만 보여줄지. 지금은 `pinnedPost`로 표시한다고 보았습니다.

## 글 상세 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-001` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/posts/{postId}` |
| 설명 | 글의 본문, 첨부 파일, 역할과 결과물 여부를 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `postId` | `integer` | 예 | 글 식별자 |

```http
GET /api/v1/team-rooms/3/posts/40 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `postId` | `integer` | 예 | 글 식별자 |
| `title` | `string` | 예 | 제목 |
| `content` | `string` | 예 | 본문 |
| `author` | `object` | 예 | 작성자. [사람 형식](#사람-형식) |
| `mine` | `boolean` | 예 | 내가 쓴 글인지. `true`일 때만 [수정하기], [삭제]를 표시하고, 방장이면 [공지 고정]도 표시 |
| `role` | `object` | 아니요 | 선택한 역할의 `roleId`, `title`. 없으면 `null` |
| `result` | `boolean` | 예 | 지금 그 역할의 결과물인지. `true`면 "○○ 역할 완료 결과물"을 표시 |
| `pinned` | `boolean` | 예 | 고정 공지인지 |
| `attachments` | `array` | 예 | 첨부 파일 목록. 먼저 올린 순서, 없으면 빈 배열 |
| `attachments[].fileId` | `integer` | 예 | 파일 식별자. 다운로드 주소를 받을 때 사용 |
| `attachments[].originalName` | `string` | 예 | 파일 이름 |
| `attachments[].contentType` | `string` | 예 | 파일 형식(MIME). 형식 아이콘은 파일 이름의 확장자로 정함 |
| `attachments[].sizeBytes` | `integer` | 예 | 파일 크기(바이트) |
| `edited` | `boolean` | 예 | 수정됨 표시 여부 |
| `createdAt` | `string` | 예 | 작성 시각 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "postId": 40,
    "title": "경쟁 서비스 조사 결과",
    "content": "세 서비스를 비교했습니다.",
    "author": { "userId": 11, "name": "파이", "left": false },
    "mine": true,
    "role": { "roleId": 21, "title": "자료 조사" },
    "result": true,
    "pinned": false,
    "attachments": [
      {
        "fileId": 71,
        "originalName": "조사.pdf",
        "contentType": "application/pdf",
        "sizeBytes": 1048576
      }
    ],
    "edited": true,
    "createdAt": "2027-01-02T14:00:00+09:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `postId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `POST_NOT_FOUND` | 글이 없거나 이 팀방의 글이 아님 |

### 동작 규칙

- 다운로드 주소는 넣지 않습니다. 5분 뒤 만료되므로 [다운로드]를 누를 때 [다운로드 주소 발급 API](#다운로드-주소-발급-api)로 받습니다.
- [진행 현황](progress.md)의 `resultPostId`와 공지 알림으로 이 글에 옵니다. 그사이 글이 삭제됐으면 `POST_NOT_FOUND`입니다.
- 종료된 팀방도 조회할 수 있습니다. 이때는 `mine`이 `true`여도 수정·삭제할 수 없습니다.
- 미결 사항: 수정됨과 결과물 표시를 화면에 둘지. 기능명세서에는 있고 Figma 글 상세에는 없어 응답에 `edited`, `result`를 남겼습니다.

## 글 작성 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-001`, `F-BRD-002`, `F-BRD-003`, `F-BRD-004`, `F-BRD-005` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/posts` |
| 설명 | 글을 등록합니다. 파일 첨부, 공지 고정, 결과물 등록을 함께 처리합니다. |
| 인증 · 권한 | 해당 팀방의 팀원. 역할은 내가 담당자인 역할만 선택 가능 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `title` | `string` | 예 | 1~100자. 공백만은 불가 |
| Body | `content` | `string` | 예 | 1~10,000자. 공백만은 불가 |
| Body | `roleId` | `integer` | 아니요 | 이 글을 결과물로 연결할 역할. 없으면 생략하거나 `null` |
| Body | `pinned` | `boolean` | 아니요 | 공지로 고정할지. 기본 `false`. `true`는 방장만 |
| Body | `fileIds` | `array<integer>` | 아니요 | 업로드를 완료한 파일. 최대 5개, 같은 번호는 한 번만. 기본 `[]` |

```http
POST /api/v1/team-rooms/3/posts HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "발표 자료 1차",
  "content": "10장으로 정리했습니다.",
  "roleId": 22,
  "pinned": false,
  "fileIds": [72]
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `postId` | `integer` | 예 | 만든 글의 식별자 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": { "postId": 45 }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 제목이나 본문 누락, 길이 초과, 같은 파일을 두 번 보냄, 허용하지 않는 필드 |
| `400` | `MISSING_REQUEST_BODY` | 본문이 비었거나 JSON이 아님 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`가 숫자가 아님 |
| `400` | `ATTACHMENT_LIMIT_EXCEEDED` | 첨부 파일이 5개를 넘음 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아닌 팀원이 `pinned`를 `true`로 보냄 |
| `403` | `NOT_ROLE_ASSIGNEE` | 내가 담당자인 역할이 아님 |
| `403` | `NOT_FILE_UPLOADER` | 내가 올린 파일이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `ROLE_NOT_FOUND` | 역할이 없거나 이 팀방의 역할이 아님 |
| `404` | `FILE_NOT_FOUND` | 파일이 없거나, 이 팀방의 게시판 파일이 아니거나, 삭제 중임 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `FILE_NOT_READY` | 업로드가 끝나지 않은 파일 |
| `409` | `FILE_ALREADY_ATTACHED` | 이미 다른 글에 첨부된 파일 |

### 동작 규칙

- 글 저장, 파일 연결, 공지 고정, 결과물 등록을 한 번에 처리합니다. 하나라도 실패하면 아무것도 저장하지 않습니다.
- `roleId`를 보내면 그 역할의 결과물로 등록하고 역할을 완료로 바꿉니다.
- 시작 전, 진행 중, 마감 지남, 이미 완료한 역할 모두 결과물을 등록할 수 있습니다. 바뀌는 상태는 [결과물](#결과물)을 따릅니다.
- 결과물 글에 첨부 파일이 없어도 됩니다.
- `pinned`가 `true`면 기존 고정 공지가 풀립니다. "기존 고정 공지가 해제돼요. 고정할까요?"는 프론트엔드가 목록의 `pinnedPost`로 판단해 보여줍니다.
- 두 화면에서 동시에 공지를 고정하면 나중에 처리된 글만 고정됩니다. 같은 역할의 결과물을 동시에 등록해도 나중에 처리된 글이 결과물입니다.
- 결과물을 등록하기 직전에 담당자가 바뀌었으면 `NOT_ROLE_ASSIGNEE`로 거부합니다.
- 같은 요청을 두 번 보내면 첨부 파일이 있을 때는 두 번째가 `FILE_ALREADY_ATTACHED`이고, 없을 때는 글이 두 개 생깁니다. 프론트엔드는 제출 중에 버튼을 막습니다.
- 미결 사항: 제목 100자, 본문 10,000자 제한은 기획에 없어 임시로 정했습니다. 프론트엔드·디자인과 정합니다.
- 미결 사항: 공지 고정은 Figma에 맞춰 방장만 할 수 있게 했습니다. 기획의 권한표에는 팀원도 가능합니다. 방장이 다른 팀원의 글도 고정할 수 있는지도 정합니다.
- 미결 사항: 결과물 등록은 Figma에 맞춰 역할을 고르면 바로 되게 했습니다. 기획에는 [결과물로 등록] 체크박스가 따로 있습니다.
- 미결 사항: Figma의 "자료 제출"(방장이 팀원에게 파일 제출을 요청하는 글)을 MVP에 넣을지. 기획에 없어 이 문서에서 뺐습니다.

## 글 수정 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-001`, `F-BRD-002`, `F-BRD-003`, `F-BRD-004`, `F-BRD-005` |
| Method · Path | `PATCH /api/v1/team-rooms/{teamRoomId}/posts/{postId}` |
| 설명 | 글의 제목, 본문, 첨부 파일, 역할, 공지 고정을 수정합니다. |
| 인증 · 권한 | 글 작성자 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `postId` | `integer` | 예 | 글 식별자 |
| Body | `title` | `string` | 아니요 | 1~100자. 공백만은 불가 |
| Body | `content` | `string` | 아니요 | 1~10,000자. 공백만은 불가 |
| Body | `roleId` | `integer` | 아니요 | 결과물로 연결할 역할. `null`이면 연결을 해제 |
| Body | `pinned` | `boolean` | 아니요 | 공지로 고정하거나 해제. 방장만 |
| Body | `fileIds` | `array<integer>` | 아니요 | 수정한 뒤 남을 첨부 파일 전체. 최대 5개. `[]`이면 모두 삭제 |

```http
PATCH /api/v1/team-rooms/3/posts/45 HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "발표 자료 2차",
  "fileIds": [72, 73]
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 길이 초과, 바꿀 필드가 하나도 없음, `title`·`content`·`pinned`·`fileIds`가 `null`, 같은 파일을 두 번 보냄, 허용하지 않는 필드 |
| `400` | `MISSING_REQUEST_BODY` | 본문이 비었거나 JSON이 아님 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `postId`가 숫자가 아님 |
| `400` | `ATTACHMENT_LIMIT_EXCEEDED` | 첨부 파일이 5개를 넘음 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_POST_AUTHOR` | 작성자가 아님. 방장도 포함 |
| `403` | `NOT_TEAM_ROOM_HOST` | 방장이 아닌 작성자가 공지 고정을 바꿈 |
| `403` | `NOT_ROLE_ASSIGNEE` | 새로 고른 역할의 담당자가 아님 |
| `403` | `NOT_FILE_UPLOADER` | 내가 올린 파일이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `POST_NOT_FOUND` | 글이 없거나 이 팀방의 글이 아님 |
| `404` | `ROLE_NOT_FOUND` | 역할이 없거나 이 팀방의 역할이 아님 |
| `404` | `FILE_NOT_FOUND` | 파일이 없거나, 이 팀방의 게시판 파일이 아니거나, 삭제 중임 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `FILE_NOT_READY` | 업로드가 끝나지 않은 파일 |
| `409` | `FILE_ALREADY_ATTACHED` | 이미 다른 글에 첨부된 파일 |

### 동작 규칙

보내지 않은 필드는 그대로 둡니다. `null`은 `roleId`에만 보낼 수 있고, 연결을 해제한다는 뜻입니다.

역할과 결과물은 수정한 뒤의 값으로 판단합니다.

| 바꾸는 내용 | 결과 |
| --- | --- |
| 이미 연결한 역할과 같은 `roleId`를 다시 보냄 | 바뀌는 것 없음. 완료 날짜도 그대로. 다른 글로 교체된 뒤여도 다시 결과물이 되지 않음 |
| 역할이 없던 글에 `roleId`를 보냄 | 지금 등록한 것으로 처리. 기존 결과물이 있으면 교체 |
| 결과물 글의 `roleId`를 다른 역할로 | 이전 역할은 되돌리고, 새 역할의 결과물로 지금 등록 |
| 결과물 글의 `roleId`를 `null`로 | 역할이 진행 중 또는 마감 지남으로 돌아감 |
| 결과물 글의 제목, 본문, 첨부만 | 완료 날짜와 상태는 그대로 |

- 담당자인지는 다른 역할로 바꿀 때만, 방장인지는 고정 상태가 바뀔 때만 확인합니다. 담당자가 바뀐 뒤에도 원래 작성자는 글의 다른 내용을 고칠 수 있습니다.
- `fileIds`에서 빠진 기존 첨부는 삭제하고, 그 크기만큼 팀방 용량을 돌려줍니다. 삭제한 파일은 되돌릴 수 없습니다.
- 수정됨은 제목, 본문, 첨부가 실제로 바뀌었을 때만 표시합니다. 역할이나 공지만 바꾸면 표시하지 않습니다.
- 고정되지 않은 글을 `pinned: true`로 바꾸면 기존 고정이 풀리고 알림을 보냅니다. 이미 고정된 글에 다시 보내면 알림을 보내지 않습니다.
- 같은 요청을 두 번 보내도 결과가 같습니다. 두 화면에서 동시에 수정하면 필드마다 나중에 처리된 값이 남습니다.
- 미결 사항: 글을 수정해 역할을 바꾸거나 해제했을 때 역할의 상태. 기획에 없어 글 삭제와 같은 규칙을 썼습니다.
- 미결 사항: 마감 후에 결과물 글의 첨부 파일만 바꿔도 완료를 유지할지. 지금은 유지합니다.
- 미결 사항: 마감 후에 결과물을 다른 글로 교체하면 지각 완료로 볼지. 지금은 지각 완료로 봅니다.
- 미결 사항: 수정해서 공지로 고정할 때도 알림을 보낼지. 지금은 보냅니다.

## 글 삭제 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-001`, `F-BRD-005` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/posts/{postId}` |
| 설명 | 글과 첨부 파일을 삭제합니다. |
| 인증 · 권한 | 글 작성자 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `postId` | `integer` | 예 | 글 식별자 |

```http
DELETE /api/v1/team-rooms/3/posts/45 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `postId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_POST_AUTHOR` | 작성자가 아님. 방장도 포함 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `POST_NOT_FOUND` | 글이 없거나 이 팀방의 글이 아님. 이미 삭제한 글도 포함 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 첨부 파일도 함께 삭제하고 그 크기만큼 팀방 용량을 한 번만 돌려줍니다. [자료 모아보기](team-room.md)에서도 바로 사라집니다.
- 스토리지의 실제 파일은 뒤이어 지웁니다. 실패하면 정리 작업이 다시 지웁니다.
- 결과물 글이면 역할이 마감 전은 진행 중, 마감 후는 마감 지남으로 돌아갑니다. 교체되기 전의 결과물로 되돌리지 않습니다.
- 고정 공지를 삭제하면 고정 공지가 없는 상태가 됩니다. 이전 공지를 다시 고정하지 않습니다.
- 삭제 확인 모달은 프론트엔드가 보여줍니다.
- 미결 사항: 나간 팀원의 글과 파일을 누가 지울 수 있는지. 지금은 아무도 지울 수 없습니다.

## 업로드 주소 발급 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-003`, `F-BRD-005`, `F-BRD-006`, `F-BRD-007`, `F-CHT-002`, `F-CHT-007` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/files/presign` |
| 설명 | 파일을 스토리지에 직접 올릴 수 있는 5분짜리 주소를 발급합니다. 게시판과 채팅이 함께 씁니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Body | `source` | `string` | 예 | 게시판은 `BOARD`, 채팅은 `CHAT` |
| Body | `fileName` | `string` | 예 | 확장자를 포함한 원래 파일 이름. 1~255자 |
| Body | `contentType` | `string` | 예 | MIME 타입. 1~100자. 비어 있으면 프론트엔드가 확장자로 채움 |
| Body | `sizeBytes` | `integer` | 예 | 파일 크기(바이트). 0 이상, 게시판 52,428,800 이하, 채팅 20,971,520 이하 |

```http
POST /api/v1/team-rooms/3/files/presign HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "source": "BOARD",
  "fileName": "발표자료.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 2097152
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `fileId` | `integer` | 예 | 파일 식별자 |
| `uploadUrl` | `string` | 예 | 파일을 `PUT`으로 올릴 주소 |
| `expiresAt` | `string` | 예 | 주소 만료 시각. 발급하고 5분 뒤 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "fileId": 72,
    "uploadUrl": "https://storage.example.com/...",
    "expiresAt": "2027-01-05T14:05:00+09:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 길이 초과, `source`가 다른 값, `sizeBytes`가 음수 |
| `400` | `MISSING_REQUEST_BODY` | 본문이 비었거나 JSON이 아님 |
| `400` | `TYPE_MISMATCH` | `teamRoomId`가 숫자가 아님 |
| `400` | `UNSUPPORTED_FILE_TYPE` | 허용하지 않는 확장자이거나 확장자가 없음 |
| `400` | `FILE_TOO_LARGE` | 게시판 50MB, 채팅 20MB를 초과함 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `409` | `TEAM_ROOM_STORAGE_EXCEEDED` | 팀방 총용량 1GB를 초과함 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |

### 동작 규칙

- 파일마다 한 번씩, 올리기 직전에 호출합니다.
- 스토리지에 올릴 때는 `Content-Type` 헤더에 요청한 `contentType`과 같은 값을 넣습니다. 다른 형식이나 크기로 올리면 스토리지가 거부합니다.
- 5분이 지나 올리지 못했거나 업로드가 실패하면, 업로드 취소 API를 호출한 뒤 이 API로 새 주소를 받습니다. 새 주소에는 새 `fileId`가 나옵니다.
- 같은 요청을 두 번 보내면 파일이 두 개 만들어지고 용량도 두 번 잡힙니다. 쓰지 않는 쪽은 취소하거나 1시간 뒤 정리됩니다.
- 글당 5개 제한은 글을 작성하거나 수정할 때 확인합니다. 화면에서는 6개째를 고를 수 없게 합니다.
- 스토리지 안의 경로는 응답에 넣지 않습니다.
- 미결 사항: [채팅](chat.md)의 파일 업로드 URL 발급 API와 주소가 같습니다. `source`로 구분해 한 API로 쓰는 것을 제안하며, 채팅 담당자와 정합니다.
- 미결 사항: 채팅 파일도 확장자로만 확인할지, MIME 타입도 확인할지 채팅 담당자와 정합니다. HWP는 MIME 타입이 비어 올 수 있습니다.

## 업로드 완료 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-005`, `F-BAT-002` |
| Method · Path | `POST /api/v1/team-rooms/{teamRoomId}/files/{fileId}/complete` |
| 설명 | 스토리지에 올라간 파일을 확인하고 업로드 완료로 바꿉니다. |
| 인증 · 권한 | 파일을 올린 사람 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `fileId` | `integer` | 예 | 주소를 발급할 때 받은 파일 식별자 |

```http
POST /api/v1/team-rooms/3/files/72/complete HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `fileId` | `integer` | 예 | 파일 식별자 |
| `originalName` | `string` | 예 | 파일 이름 |
| `contentType` | `string` | 예 | 파일 형식(MIME) |
| `sizeBytes` | `integer` | 예 | 파일 크기(바이트) |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "fileId": 72,
    "originalName": "발표자료.pdf",
    "contentType": "application/pdf",
    "sizeBytes": 2097152
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `fileId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_FILE_UPLOADER` | 내가 올린 파일이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `FILE_NOT_FOUND` | 파일이 없거나, 이 팀방의 파일이 아니거나, 취소·정리됨 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `FILE_NOT_READY` | 스토리지에 파일이 아직 없음 |
| `409` | `FILE_SIZE_MISMATCH` | 실제 크기가 주소를 받을 때 보낸 크기와 다름 |

### 동작 규칙

- `FILE_NOT_READY`면 파일 상태를 그대로 둡니다. 업로드가 끝난 뒤 다시 호출할 수 있습니다.
- `FILE_SIZE_MISMATCH`면 파일을 지우고 용량을 돌려줍니다. 처음부터 다시 올려야 합니다. 화면에는 "파일을 올리지 못했어요. 다시 시도해 주세요"를 보여줍니다.
- 이미 완료한 파일에 다시 호출해도 같은 응답을 줍니다.
- 완료와 취소, 정리가 겹치면 먼저 처리된 것만 적용합니다. 취소나 정리가 먼저면 `FILE_NOT_FOUND`입니다.

## 업로드 취소 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-003`, `F-BRD-005` |
| Method · Path | `DELETE /api/v1/team-rooms/{teamRoomId}/files/{fileId}` |
| 설명 | 올리는 중이거나, 올렸지만 아직 글이나 채팅에 쓰지 않은 파일을 삭제합니다. |
| 인증 · 권한 | 파일을 올린 사람 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `fileId` | `integer` | 예 | 파일 식별자 |

```http
DELETE /api/v1/team-rooms/3/files/72 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `fileId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `403` | `NOT_FILE_UPLOADER` | 내가 올린 파일이 아님 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `FILE_NOT_FOUND` | 파일이 없거나, 이 팀방의 파일이 아니거나, 이미 취소·정리됨 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `FILE_ALREADY_ATTACHED` | 이미 글에 첨부했거나 채팅으로 보낸 파일 |

### 동작 규칙

- 글쓰기 화면의 [X 첨부 취소]와 글쓰기 취소에 사용합니다.
- 이미 글에 첨부한 파일은 [글 수정 API](#글-수정-api)의 `fileIds`에서 빼서 삭제합니다. 채팅으로 보낸 파일은 삭제할 수 없습니다.
- 용량은 바로 돌려줍니다. 두 번 호출하면 두 번째는 `FILE_NOT_FOUND`이고 용량을 다시 빼지 않습니다. 프론트엔드는 이미 취소된 것으로 처리합니다.
- 취소한 뒤에도 업로드 주소는 최대 5분 동안 살아 있습니다. 그사이 파일이 올라와도 정리 작업이 지웁니다.

## 다운로드 주소 발급 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-BRD-006`, `F-TRM-001`, `F-CHT-007` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/files/{fileId}/download-url` |
| 설명 | 파일을 내려받을 수 있는 5분짜리 주소를 발급합니다. 게시판과 채팅이 함께 씁니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Path | `fileId` | `integer` | 예 | 파일 식별자 |

```http
GET /api/v1/team-rooms/3/files/71/download-url HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `downloadUrl` | `string` | 예 | 파일을 내려받을 주소 |
| `expiresAt` | `string` | 예 | 주소 만료 시각. 발급하고 5분 뒤 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "downloadUrl": "https://storage.example.com/...",
    "expiresAt": "2027-01-05T14:05:00+09:00"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `TYPE_MISMATCH` | `teamRoomId`, `fileId`가 숫자가 아님 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `404` | `TEAM_ROOM_NOT_FOUND` | 팀방이 없거나 팀원이 아님 |
| `404` | `FILE_NOT_FOUND` | 파일이 없거나, 이 팀방의 파일이 아니거나, 삭제됨. 다른 사람이 아직 글이나 채팅에 쓰지 않은 파일도 포함 |
| `409` | `TEAM_ROOM_CLOSED` | 종료된 팀방 |
| `409` | `FILE_NOT_READY` | 내가 올리는 중인 파일 |

### 동작 규칙

- [다운로드]를 누를 때마다 호출합니다. 받은 주소를 저장해 두고 다시 쓰지 않습니다. 만료됐으면 다시 호출합니다.
- 내려받은 파일의 이름은 원래 파일 이름입니다. 브라우저에서 바로 열지 않고 내려받게 합니다.
- 글이나 채팅에 아직 쓰지 않은 파일은 올린 사람만 내려받을 수 있습니다.
- 종료된 팀방에서는 게시판 파일과 채팅 파일 모두 거부합니다.
- 미결 사항: 채팅의 `FILE` 메시지에 파일 주소 대신 `fileId`를 담을지 채팅 담당자와 정합니다. 주소는 5분 뒤 만료됩니다.
