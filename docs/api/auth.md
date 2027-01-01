# 로그인

JSON 응답 본문은 [API 공통 응답](common-response.md)을 따릅니다. 성공 응답의 필드 표는 `data`의 내용을 설명합니다. `201 Created` 응답의 `code`는 `RESOURCE_CREATED`입니다.

| 1depth | 2depth | 3depth | Function-ID |
| --- | --- | --- | --- |
| 로그인 | 소셜 로그인 | 카카오·애플 로그인 | `F-AUTH-001` |
| 로그인 | 회원가입 | 프로필 입력 | `F-AUTH-002` |
| 로그인 | 회원가입 | 필수 약관 동의 | `F-AUTH-003` |

> 초안입니다. 경로, 필드, 오류 코드는 구현 전에 확정합니다. 로그아웃과 계정 탈퇴는 [마이페이지](my-page.md)의 `F-MYP-005`, `F-MYP-006`에서 다룹니다.

## 공통 규칙

- 토큰은 세 종류입니다. 로그인 후 API 호출에 쓰는 **액세스 토큰**, 액세스 토큰을 다시 받는 **리프레시 토큰**, 아직 가입하지 않은 사용자가 회원가입 API에만 쓰는 **가입 토큰**입니다.
- 인증이 필요한 API는 `Authorization: Bearer <access-token>` 헤더로 호출합니다.
- 로그인 유지 기간은 30일입니다. 리프레시 토큰을 재발급할 때마다 만료를 30일로 연장하므로 30일 동안 접속하지 않으면 로그아웃됩니다.
- 여러 기기에서 동시에 로그인할 수 있습니다. 리프레시 토큰은 기기별로 저장합니다.
- 소셜 로그인만 지원하며 제공자는 카카오(`kakao`)와 애플(`apple`)입니다.

로그인 순서는 **소셜 로그인 → (미가입이면) 약관 조회 → 회원가입 → 홈**입니다.

## 소셜 로그인 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-AUTH-001` |
| Method · Path | `POST /api/v1/auth/social/{provider}` |
| 설명 | 소셜 제공자의 ID 토큰을 검증하고, 가입한 회원이면 로그인 토큰을, 미가입자면 가입 토큰을 발급합니다. |
| 인증 · 권한 | 인증 불필요 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Path | `provider` | `string` | 예 | `kakao`, `apple` |
| Body | `idToken` | `string` | 예 | 클라이언트가 소셜 로그인으로 받은 ID 토큰 |
| Body | `authorizationCode` | `string` | 조건부 | `apple`이면 필수. 탈퇴 시 애플 토큰 해지에 필요한 애플 리프레시 토큰을 받는 데 씀 |

```http
POST /api/v1/auth/social/kakao HTTP/1.1
Content-Type: application/json

{
  "idToken": "eyJhbGciOi..."
}
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `registered` | `boolean` | 예 | 가입을 마친 회원인지 |
| `accessToken` | `string` | 아니요 | 액세스 토큰. 미가입자면 `null` |
| `refreshToken` | `string` | 아니요 | 리프레시 토큰. 미가입자면 `null` |
| `signupToken` | `string` | 아니요 | 회원가입 API에 쓰는 가입 토큰. 가입한 회원이면 `null` |

가입한 회원

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "registered": true,
    "accessToken": "<access-token>",
    "refreshToken": "<refresh-token>",
    "signupToken": null
  }
}
```

미가입자

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "registered": false,
    "accessToken": null,
    "refreshToken": null,
    "signupToken": "<signup-token>"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `idToken`이 없음, `apple`인데 `authorizationCode`가 없음 |
| `400` | `UNSUPPORTED_PROVIDER` | `kakao`, `apple` 외의 제공자 |
| `401` | `INVALID_SOCIAL_TOKEN` | ID 토큰의 서명·만료·대상(`aud`) 검증 실패 |

### 동작 규칙

- 카카오는 OIDC 공개키로, 애플은 애플 공개키로 ID 토큰을 검증합니다.
- `(provider, providerId)`로 가입을 마친 회원을 찾습니다. 없으면 **계정을 만들지 않고** 가입 토큰만 발급합니다. 프로필 입력 전에 이탈해도 남는 데이터가 없습니다.
- 미가입자도 `200`과 `SUCCESS`로 응답하고, 클라이언트는 `registered`로 회원가입 화면 이동을 판단합니다.
- `INVALID_SOCIAL_TOKEN`이면 화면에 "로그인에 실패했어요. 다시 시도해 주세요."를 표시합니다.

## 약관 목록 조회 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-AUTH-003` |
| Method · Path | `GET /api/v1/terms` |
| 설명 | 회원가입 화면의 약관 동의 체크박스와 [보기] 링크에 필요한 약관 정보를 조회합니다. |
| 인증 · 권한 | 인증 불필요 |

### 요청

요청 본문과 경로·쿼리 파라미터가 없습니다.

```http
GET /api/v1/terms HTTP/1.1
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `terms` | `array` | 예 | 약관 목록 |
| `terms[].type` | `string` | 예 | `SERVICE`, `PRIVACY`, `CONTACT_VIEW` |
| `terms[].version` | `string` | 예 | 현재 약관 버전. 회원가입 요청에 그대로 담음 |
| `terms[].title` | `string` | 예 | 약관 제목 |
| `terms[].required` | `boolean` | 예 | 필수 동의 여부 |
| `terms[].url` | `string` | 예 | 약관 본문이 있는 노션 페이지 주소 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "terms": [
      {
        "type": "SERVICE",
        "version": "1.0",
        "title": "서비스 이용약관",
        "required": true,
        "url": "https://www.notion.so/..."
      },
      {
        "type": "PRIVACY",
        "version": "1.0",
        "title": "개인정보 수집·이용 동의",
        "required": true,
        "url": "https://www.notion.so/..."
      },
      {
        "type": "CONTACT_VIEW",
        "version": "1.0",
        "title": "방장의 팀원 연락처 열람 동의",
        "required": true,
        "url": "https://www.notion.so/..."
      }
    ]
  }
}
```

### 오류 응답

공통 오류 외에 이 API만의 오류는 없습니다.

### 동작 규칙

- 약관 본문은 노션에 두고, 서버는 종류별 현재 버전과 노션 링크만 설정으로 관리합니다. 약관을 바꾸면 노션 문서와 서버 설정의 버전을 함께 올립니다.
- 동의는 별도 API 없이 회원가입 요청에 함께 보냅니다.
- 미결 사항: 기능명세서와 Figma 플로우차트는 필수 약관 3개이지만, UI 예시안 개편 화면에는 2개(서비스 이용약관, 개인정보 수집·이용)만 있습니다. 화면을 3개로 맞출지 기획에서 확인합니다.

## 회원가입 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | `F-AUTH-002`, `F-AUTH-003` |
| Method · Path | `POST /api/v1/users` |
| 설명 | 프로필과 필수 약관 동의를 받아 회원을 만들고 로그인 토큰을 발급합니다. |
| 인증 · 권한 | 가입 토큰을 가진 미가입자 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Header | `Authorization` | `string` | 예 | `Bearer <signup-token>` |
| Body | `name` | `string` | 예 | 1~50자 |
| Body | `school` | `string` | 예 | 1~100자. 직접 입력 |
| Body | `department` | `string` | 예 | 1~100자 |
| Body | `contactPhone` | `string` | 예 | 하이픈을 제거한 뒤 `010`으로 시작하는 11자리 숫자 |
| Body | `agreedTerms` | `array<object>` | 예 | 동의한 약관 목록. 필수 약관을 모두 포함 |
| Body | `agreedTerms[].type` | `string` | 예 | 약관 목록 조회의 `type` 값 |
| Body | `agreedTerms[].version` | `string` | 예 | 약관 목록 조회의 `version` 값 |

```http
POST /api/v1/users HTTP/1.1
Authorization: Bearer <signup-token>
Content-Type: application/json

{
  "name": "유니",
  "school": "유니대학교",
  "department": "컴퓨터공학과",
  "contactPhone": "01000000000",
  "agreedTerms": [
    { "type": "SERVICE", "version": "1.0" },
    { "type": "PRIVACY", "version": "1.0" },
    { "type": "CONTACT_VIEW", "version": "1.0" }
  ]
}
```

### 성공 응답

**HTTP 상태 코드** `201 Created`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `userId` | `integer` | 예 | 회원 식별자 |
| `accessToken` | `string` | 예 | 액세스 토큰 |
| `refreshToken` | `string` | 예 | 리프레시 토큰 |

```json
{
  "success": true,
  "code": "RESOURCE_CREATED",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "userId": 1,
    "accessToken": "<access-token>",
    "refreshToken": "<refresh-token>"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | 형식·길이 오류, 필수 입력 누락 (`errors` 포함) |
| `400` | `CONSENT_REQUIRED` | 필수 약관 중 동의하지 않은 것이 있음 |
| `400` | `INVALID_TERMS_VERSION` | 없는 약관 종류이거나 현재 버전이 아닌 약관 |
| `401` | `UNAUTHENTICATED` | 가입 토큰이 없거나 만료됨 |
| `409` | `DUPLICATE_RESOURCE` | 이미 가입을 마친 소셜 계정 |

### 동작 규칙

- 가입 토큰의 `provider`, `providerId`로 이 시점에 회원을 만듭니다.
- 동의한 약관의 종류와 버전을 동의 시각과 함께 저장합니다. 약관 본문은 저장하지 않습니다.
- 가입 후 바로 로그인 상태가 되고, 클라이언트는 홈으로 이동합니다.
- 연락처는 하이픈 없이 저장합니다. 화면의 하이픈은 프론트엔드 표시용입니다.
- 학교 검색 선택은 MVP 이후로 미룹니다.
- 미결 사항: 기능명세서는 이름·학교·학과·연락처를 받지만, Figma 회원가입 화면은 연락처가 없고 학번(선택)이 있으며 학과가 선택입니다. 연락처를 가입 때 받을지, 팀방 만들기·참여 때 받을지 기획에서 정합니다.

## 토큰 재발급 API

| 항목 | 내용 |
| --- | --- |
| Function-ID | 없음 (로그인 유지) |
| Method · Path | `POST /api/v1/auth/refresh` |
| 설명 | 리프레시 토큰으로 새 액세스 토큰과 리프레시 토큰을 발급합니다. |
| 인증 · 권한 | 유효한 리프레시 토큰을 가진 사용자 |

### 요청

| 위치 | 이름 | 타입 | 필수 | 제약 · 설명 |
| --- | --- | --- | --- | --- |
| Body | `refreshToken` | `string` | 예 | 로그인 또는 이전 재발급에서 받은 리프레시 토큰 |

```http
POST /api/v1/auth/refresh HTTP/1.1
Content-Type: application/json

{
  "refreshToken": "<refresh-token>"
}
```

### 성공 응답

**HTTP 상태 코드** `200 OK`

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `accessToken` | `string` | 예 | 새 액세스 토큰 |
| `refreshToken` | `string` | 예 | 새 리프레시 토큰 |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "accessToken": "<access-token>",
    "refreshToken": "<refresh-token>"
  }
}
```

### 오류 응답

| HTTP 상태 | 오류 코드 | 발생 조건 |
| --- | --- | --- |
| `400` | `INVALID_INPUT_VALUE` | `refreshToken`이 없음 |
| `401` | `UNAUTHENTICATED` | 만료·위조되었거나 로그아웃으로 폐기된 리프레시 토큰 |

### 동작 규칙

- 재발급할 때마다 리프레시 토큰을 새로 발급하고 기존 토큰은 폐기합니다.
- 새 리프레시 토큰의 만료는 다시 30일입니다.
- 미결 사항: 리프레시 토큰 저장소(Redis 또는 테이블)가 ERD에 없습니다.
