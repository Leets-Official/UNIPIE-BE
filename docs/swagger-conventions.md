# Swagger 작성 가이드

Swagger UI는 Spring MVC 컨트롤러와 DTO에서 OpenAPI 문서를 생성합니다. API 계약을 바꿀 때는 [도메인별 API 명세](api/README.md), Swagger 설명과 관련 테스트를 함께 수정합니다. 오류 코드와 응답 구조는 [공통 응답 형식](api/common-response.md)을 따릅니다.

## 제목과 버전

Swagger UI 상단의 제목과 버전은 `UnipieApplication`의 `@OpenAPIDefinition(info = @Info(...))`에서 관리합니다. 문서 제목은 `UNIPIE API`이고, 버전은 API 경로 `/api/v1`에 맞춰 `v1`로 표시합니다.

## 컨트롤러에 작성할 항목

| 어노테이션 | 작성 위치 | 넣을 내용 |
| --- | --- | --- |
| `@Tag` | 컨트롤러 클래스 | 관련 API를 묶는 한국어 기능 이름과 그룹 설명 |
| `@Operation` | 엔드포인트 메서드 | 요약에는 동작을 한 줄로 적고, 설명에는 호출 권한과 상태에 따라 달라지는 주요 규칙을 적습니다. |
| `@ApiResponse` | 컨트롤러 클래스 또는 엔드포인트 메서드 | 클래스에는 모든 메서드에 적용되는 공통 응답을 적고, 메서드에는 성공 상태와 주요 오류 상태를 적습니다. 같은 HTTP 상태를 공유하는 오류 코드는 응답 하나에 함께 적습니다. |

응답 본문이 있는 성공 응답은 컨트롤러의 반환 타입으로 스키마를 생성합니다. `204 No Content`는 `content = @Content`로 본문이 없음을 표시합니다. 오류 응답은 공통 응답 스키마와 클라이언트가 처리할 오류 코드를 지정합니다. 보호 API에는 로그인 필요 여부와 `401 UNAUTHENTICATED`를 적습니다. Swagger의 `Authorize` 설정은 실제 Bearer 토큰 검증을 연동할 때 추가합니다.

요청 필드의 필수 여부와 제약은 DTO와 Bean Validation을 기준으로 확인합니다. Swagger에서 타입만으로 의미가 드러나지 않는 필드는 DTO에 `@Schema`로 설명하거나, 쿼리·경로 파라미터라면 `@Parameter`를 사용합니다.

## 예시

[푸시 구독 해제 API](api/my-page.md#푸시-구독-해제-api)에는 로그인한 계정이 자기 구독만 삭제할 수 있다는 규칙과, 본인에게 연결된 토큰이 없어도 `204`를 반환한다는 점을 적습니다.

```java
@Tag(name = "푸시 구독", description = "계정별 웹 푸시 구독과 앱 푸시 토큰을 관리합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content = @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiResponse.class)))
```

```java
@Operation(
        summary = "푸시 구독 해제",
        description = "로그인한 본인의 푸시 구독만 삭제합니다. 본인에게 연결된 토큰이 없어도 성공합니다.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "푸시 구독 해제 요청을 처리했습니다.",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "INVALID_INPUT_VALUE · 삭제할 토큰이 없거나 올바르지 않습니다.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiResponse.class)))
        })
```

예시에서 `ApiResponse.class`는 프로젝트의 공통 응답 타입입니다. OpenAPI 어노테이션은 같은 이름을 쓰므로 패키지 이름까지 적습니다.

## 로컬 확인

1. [로컬 실행 방법](../README.md#로컬-실행)에 따라 앱을 시작합니다.
2. [Swagger UI](http://localhost:8080/swagger-ui.html)에서 기능 태그, 요약, 설명과 응답 상태를 확인합니다.
3. [OpenAPI JSON](http://localhost:8080/v3/api-docs)의 `paths`에서 해당 경로와 메서드를 찾아 응답 코드, 스키마와 본문 유무가 명세와 일치하는지 확인합니다.
