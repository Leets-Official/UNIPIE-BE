# 팀방 홈

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 팀방 | 팀방 홈 | 자료 모아보기 | `F-TRM-001` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 백엔드 기능 명세의 `F-BRD-007`(자료 보관함)도 이 문서에서 다룹니다.

## 공통 규칙

- 팀원이 아니면(나감·강퇴 포함) 대상이 없는 것처럼 `404 TEAM_ROOM_NOT_FOUND`로 응답합니다.
- 팀방이 종료(활동 마감일 + 7일)되면 목록 조회만 되고, 파일 다운로드는 `409 TEAM_ROOM_CLOSED`로 거부합니다.
- 시각은 `2027-01-05T14:00:00+09:00` 형식입니다.

## 자료 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-TRM-001`, `F-BRD-007` |
| Method · Path | `GET /api/v1/team-rooms/{teamRoomId}/files` |
| 설명 | 게시글에 첨부된 파일을 글별로 묶어 최신 글부터 조회합니다. |
| 인증 · 권한 | 해당 팀방의 팀원 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `teamRoomId` | `integer` | 예 | 팀방 식별자 |
| Query | `cursor` | `integer` | 아니요 | 앞 응답의 `nextCursor`. 없으면 최신 글부터 조회 |
| Query | `size` | `integer` | 아니요 | 한 번에 받을 글 묶음 수. 기본 20, 1~50 |

```http
GET /api/v1/team-rooms/3/files?size=20 HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `groups` | `array` | 예 | 글별 묶음. 첨부 파일이 있는 글만 나오고, 없으면 빈 배열 |
| `groups[].post` | `object` | 예 | 원본 글의 `postId`, `title`. [글 보기]에 사용 |
| `groups[].role` | `object` | 아니요 | 글에 연결된 역할의 `roleId`, `title`. 없으면 `null` |
| `groups[].files` | `array` | 예 | 이 글의 첨부 파일. 최대 5개. "2개" 표시는 이 배열의 개수를 사용 |
| `groups[].files[].fileId` | `integer` | 예 | 파일 식별자. [다운로드 주소](board.md#다운로드-주소-발급-api)를 받을 때 사용 |
| `groups[].files[].originalName` | `string` | 예 | 파일 이름. 형식 아이콘은 확장자로 정함 |
| `groups[].files[].contentType` | `string` | 예 | 파일 형식(MIME) |
| `groups[].files[].sizeBytes` | `integer` | 예 | 파일 크기(바이트) |
| `groups[].files[].uploader` | `object` | 예 | 올린 사람. [사람 형식](board.md#사람-형식) |
| `groups[].files[].uploadedAt` | `string` | 예 | 올린 시각 |
| `nextCursor` | `integer` | 아니요 | 다음 목록이 없으면 `null` |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "groups": [
      {
        "post": { "postId": 40, "title": "경쟁 서비스 조사 결과" },
        "role": { "roleId": 21, "title": "자료 조사" },
        "files": [
          {
            "fileId": 71,
            "originalName": "조사.pdf",
            "contentType": "application/pdf",
            "sizeBytes": 1048576,
            "uploader": { "userId": 11, "name": "파이", "left": false },
            "uploadedAt": "2027-01-02T13:55:00+09:00"
          }
        ]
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

- 글에 첨부된 게시판 파일만 나옵니다. 채팅 파일, 올리는 중인 파일, 글에 등록하지 않은 파일은 나오지 않습니다.
- 나중에 등록한 글이 먼저 나오고, 글 안에서는 나중에 올린 파일이 먼저 나옵니다. `nextCursor`는 이번 목록 마지막 글의 `postId`입니다. 글 단위로 나누므로 한 글의 파일이 두 번에 나뉘지 않습니다.
- `uploadedAt`은 업로드 주소를 받은 시각입니다. 완료 시각은 따로 저장하지 않으며, 두 시각은 보통 몇 초에서 몇 분 차이입니다.
- [보기]의 자료 상세는 이 응답으로 만들고 따로 조회하지 않습니다.
- 글을 삭제하거나 수정해서 파일을 빼면 목록에서도 사라집니다.
- 나간 팀원의 파일도 남습니다. 종료된 팀방도 목록은 조회할 수 있습니다. 이때 화면은 [보기]와 [글 보기]를 표시하지 않습니다.
- 미결 사항: 묶음 순서를 글 시각으로 할지 파일 시각으로 할지. Figma에 기준이 없어 글을 등록한 순서로 정했습니다.
- 미결 사항: Figma의 [직접 업로드]와 "제출 자료" 탭을 MVP에 넣을지. 기획에 없어 이 문서에서 뺐습니다.
- 미결 사항: 역할로 거르는 기능이 필요한지. Figma에 없어 뺐고, 연결된 역할은 응답에 넣었습니다.
