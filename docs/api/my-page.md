# 마이페이지

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 마이페이지 | 프로필·계정 | 프로필 확인 | `F-MYP-001` |
| 마이페이지 | 프로필·계정 | 연락처 수정 | `F-MYP-002` |
| 마이페이지 | 프로필·계정 | 로그아웃 | `F-MYP-005` |
| 마이페이지 | 프로필·계정 | 계정 탈퇴 | `F-MYP-006` |
| 마이페이지 | 설정·문의 | 채팅 푸시 알림 설정 | `F-MYP-003` |
| 마이페이지 | 설정·문의 | 문의 | `F-MYP-004` |

> 설계 예시입니다. 경로, 인증 헤더, 요청·응답 필드와 오류 코드는 구현 전에 확정합니다.

## 프로필 확인 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-MYP-001` |
| Method · Path | `GET /api/v1/me` |
| 설명 | 인증된 사용자의 프로필을 조회합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

요청 본문과 경로·쿼리 파라미터가 없습니다.

```http
GET /api/v1/me HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `name` | `string` | 아니요 | 이름. 없으면 `null` |
| `school` | `string` | 아니요 | 학교. 없으면 `null` |
| `department` | `string` | 아니요 | 학과. 없으면 `null` |
| `contactPhone` | `string` | 아니요 | 연락처. 없으면 `null` |
| `chatPushEnabled` | `boolean` | 예 | 채팅 푸시 전체 ON/OFF |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "name": "유니",
    "school": "유니대학교",
    "department": "컴퓨터공학과",
    "contactPhone": "01000000000",
    "chatPushEnabled": true
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |

```json
{
  "success": false,
  "code": "UNAUTHENTICATED",
  "message": "유효한 인증 정보가 없습니다.",
  "data": null
}
```

### 동작 규칙

팀원의 프로필 조회는 별도 기능입니다.

## 내 정보 수정 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-MYP-002`, `F-MYP-003` |
| Method · Path | `PATCH /api/v1/me` |
| 설명 | 내 연락처와 알림 설정을 변경합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `contactPhone` | `string` | 아니요 | 하이픈을 제거한 뒤 `010`으로 시작하는 11자리 숫자 |
| Body | `chatPushEnabled` | `boolean` | 아니요 | 채팅 푸시 알림 수신 여부 |

```http
PATCH /api/v1/me HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "contactPhone": "01000000000",
  "chatPushEnabled": false
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `400` | `INVALID_INPUT_VALUE` | 형식·타입 오류, `null`, 허용하지 않는 필드 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "contactPhone",
      "reason": "올바른 전화번호 형식이 아닙니다."
    }
  ]
}
```

### 동작 규칙

- 요청에 담긴 필드만 수정하고, 생략한 필드는 그대로 둡니다. 빈 객체는 아무것도 바꾸지 않습니다.
- 수정할 수 있는 필드는 위 두 개뿐입니다. 이름·학교·학과 등 다른 필드가 들어오면 거부합니다.
- 두 필드 모두 `null`은 보낼 수 없습니다.
- 하나라도 검증에 실패하면 아무것도 바꾸지 않습니다.
- 연락처는 하이픈 없이 저장합니다.
- 채팅 푸시의 기본값은 ON이고 모든 팀방에 똑같이 적용합니다. OFF면 웹·앱 모두 채팅 푸시를 보내지 않습니다.
- 백엔드 기능 명세의 `F-MYP-011`에 해당합니다.

## 문의 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-MYP-004` |
| Method · Path | `POST /api/v1/me/inquiries` |
| 설명 | 문의 내용을 접수합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- | --- |
| Body | `title` | `string` | 예 | 문의 제목. 공백만 입력할 수 없으며 최대 100자 |
| Body | `message` | `string` | 예 | 문의 본문. 공백만 입력할 수 없으며 최대 5,000자 |

```http
POST /api/v1/me/inquiries HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "title": "알림 문의",
  "message": "채팅 알림이 오지 않습니다."
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `inquiryId` | `integer` | 예 | 접수된 문의 식별자 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "리소스가 생성되었습니다.",
  "data": {
    "inquiryId": 42
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `400` | `INVALID_INPUT_VALUE` | 필수 입력 누락, 공백 입력, 타입 또는 길이 조건 위반 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "title",
      "reason": "필드 값이 올바르지 않습니다."
    }
  ]
}
```

### 동작 규칙

문의는 로그인한 회원의 ID와 접수 시각을 함께 저장합니다. 접수가 완료되면 문의 식별자를 반환합니다.

## 로그아웃 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-MYP-005` |
| Method · Path | `POST /api/v1/auth/logout` |
| 설명 | 현재 기기의 세션을 종료합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `refreshToken` | `string` | 예 | 이 기기의 리프레시 토큰 |
| Body | `pushToken` | `string` | 아니요 | 이 기기의 푸시 구독 `token`. 푸시 구독을 저장한 기기만 보냄 |

```http
POST /api/v1/auth/logout HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "refreshToken": "<refresh-token>",
  "pushToken": "<fcm-token>"
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `refreshToken`이 없음 |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |

```json
{
  "success": false,
  "code": "UNAUTHENTICATED",
  "message": "유효한 인증 정보가 없습니다.",
  "data": null
}
```

### 동작 규칙

- 확인 없이 바로 처리하며, **현재 기기만** 로그아웃합니다.
- 요청한 리프레시 토큰을 폐기하고, 현재 액세스 토큰은 남은 만료 시간 동안 사용할 수 없게 합니다.
- `pushToken`이 있으면 그 푸시 구독을 삭제해 로그아웃한 기기로 채팅 푸시가 가지 않게 합니다. 없는 구독이어도 성공으로 응답합니다.
- 토큰 발급과 재발급은 [로그인](auth.md)에서 다룹니다.

## 계정 탈퇴 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-MYP-006` |
| Method · Path | `DELETE /api/v1/me` |
| 설명 | 본인 계정을 탈퇴 처리합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

요청 본문과 경로·쿼리 파라미터가 없습니다.

```http
DELETE /api/v1/me HTTP/1.1
Authorization: Bearer <access-token>
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `409` | `HAS_ACTIVE_TEAM_ROOM` | 참여 중인 팀방 가운데 종료되지 않은 팀방이 있음 |

```json
{
  "success": false,
  "code": "UNAUTHENTICATED",
  "message": "유효한 인증 정보가 없습니다.",
  "data": null
}
```

### 동작 규칙

- 확인 모달만 띄우고 재인증은 하지 않습니다.
- 종료되지 않은 팀방에 참여 중이면 거부합니다. 방장은 [팀방 설정](team-settings.md)의 방장 위임(`F-SET-005`) 후 나가기 요청(`F-SET-003`)이 승인되거나, 혼자 남았으면 팀방을 삭제(`F-SET-008`)해야 하므로 같은 조건으로 막힙니다. 화면은 "진행 중인 팀방이 있어 탈퇴할 수 없어요"를 표시합니다.
- 아래를 한 트랜잭션으로 처리합니다.
  - 이름·학교·학과·연락처를 바로 삭제하고 회원을 탈퇴 상태로 바꿉니다.
  - 소셜 계정 연결(`providerId`)을 끊어 같은 카카오·애플 계정으로 다시 가입할 수 있게 합니다.
  - 모든 기기의 리프레시 토큰과 푸시 구독을 삭제하고, 약관 동의에 철회 시각을 기록합니다.
- 애플 회원은 애플 토큰 해지(`revoke`)를 호출합니다.
- 글·채팅·역할 기록은 남기고, 조회할 때 작성자를 "(나간 팀원)"으로 표시합니다.

## 푸시 구독 저장 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | 없음 (백엔드 기능 명세는 `F-MYP-009`, `F-NOT-005`) |
| Method · Path | `POST /api/v1/me/push-subscriptions` |
| 설명 | 이 기기의 웹 푸시 구독 또는 앱 토큰을 저장합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `platform` | `string` | 예 | `WEB`, `ANDROID`, `IOS` |
| Body | `token` | `string` | 예 | 웹은 구독 `endpoint`, 앱은 FCM 토큰. 최대 512자 |
| Body | `p256dh` | `string` | 조건부 | `WEB`이면 필수. 최대 100자 |
| Body | `auth` | `string` | 조건부 | `WEB`이면 필수. 최대 50자 |

```http
POST /api/v1/me/push-subscriptions HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "platform": "ANDROID",
  "token": "<fcm-token>"
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `400` | `INVALID_INPUT_VALUE` | 입력 조건 위반 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "platform",
      "reason": "WEB, ANDROID, IOS 중 하나여야 합니다."
    }
  ]
}
```

### 동작 규칙

- 같은 `token`을 다시 보내면 새로 만들지 않고 갱신합니다. 각 토큰은 한 계정에 연결되며, 다른 계정의 것이었다면 지금 계정으로 옮깁니다.
- 웹 `endpoint`는 서버가 요청을 보내는 주소이므로 `https`만 받고 내부망 주소는 거부합니다.

## 푸시 구독 해제 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | 없음 (백엔드 기능 명세는 `F-MYP-009`, `F-NOT-005`) |
| Method · Path | `DELETE /api/v1/me/push-subscriptions` |
| 설명 | 이 기기의 푸시 구독을 삭제합니다. |
| 인증 · 권한 | 로그인한 본인 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `token` | `string` | 예 | 저장할 때 보낸 값. 최대 512자 |

```http
DELETE /api/v1/me/push-subscriptions HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "token": "<fcm-token>"
}
```

### 성공 응답

**HTTP 상태 코드** `204 No Content`

응답 본문이 없습니다.

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `401` | `UNAUTHENTICATED` | 유효한 인증 정보가 없음 |
| `400` | `INVALID_INPUT_VALUE` | `token`이 없음 |

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "token",
      "reason": "푸시 토큰은 필수입니다."
    }
  ]
}
```

### 동작 규칙

- 본인의 구독만 삭제합니다. 없어도 성공으로 응답합니다.
- 로그아웃·탈퇴 때도 삭제해야 합니다. 로그아웃 담당자와 호출 방식을 정합니다.
