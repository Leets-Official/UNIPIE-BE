# Swagger 작성 가이드

Swagger UI는 Spring MVC 컨트롤러와 DTO에서 OpenAPI 문서를 생성합니다. API 계약 변경 시 [도메인별 API 명세](api/README.md), Swagger 어노테이션, 테스트를 함께 갱신합니다. 응답 구조와 오류 코드는 [API 공통 응답](api/common-response.md)을 따릅니다.

## 문서 메타데이터

상단 제목(`UNIPIE API`)과 버전(`v1`)은 [UnipieApplication.java](../src/main/java/com/unipie/backend/UnipieApplication.java)의 `@OpenAPIDefinition(info = @Info(...))`에서 관리합니다.

## 컨트롤러와 DTO 작성 기준

| 어노테이션 | 위치 | 작성 내용 |
| --- | --- | --- |
| `@Tag` | `@RestController` 클래스 (필수) | 한국어 기능 그룹명과 한 줄 설명 |
| `@Operation` | 모든 HTTP 매핑 메서드 (필수) | `summary`에 한 줄 동작 요약, `description`에 호출 권한과 상태별 주요 규칙 |
| `@ApiResponse` | 클래스(공통 응답) 또는 메서드(성공·주요 오류) | 같은 HTTP 상태를 공유하는 오류 코드는 하나의 응답에 묶어 기술 |

- **이름 충돌 주의**: 프로젝트 공통 응답 [ApiResponse.java](../src/main/java/com/unipie/backend/error/ApiResponse.java)와 이름이 같으므로 OpenAPI 어노테이션은 정규화 이름 `@io.swagger.v3.oas.annotations.responses.ApiResponse`로 작성합니다.
- **성공 응답**: 본문이 있는 응답은 컨트롤러 반환 타입으로 스키마를 자동 생성합니다. `204 No Content`는 `content = @Content`로 빈 본문을 명시합니다.
- **오류 응답**: 공통 응답 스키마(`ApiResponse.class`)와 클라이언트가 구분할 오류 코드를 명시합니다. 보호 API에는 클래스 또는 메서드에 `401 UNAUTHENTICATED`를 선언합니다.
- **필드·파라미터**: 필수 여부와 제약은 DTO와 Bean Validation을 따르며, 타입만으로 의미가 드러나지 않는 항목만 `@Schema`나 `@Parameter`로 보충합니다.
- **참고 구현**: 실제 작성 형태는 [PushSubscriptionController.java](../src/main/java/com/unipie/backend/notification/controller/PushSubscriptionController.java)와 [MeetingPollController.java](../src/main/java/com/unipie/backend/calendar/controller/MeetingPollController.java)를 참고합니다.

## 로컬 확인

1. [로컬 실행 가이드](local-run.md)에 따라 앱을 실행합니다.
2. [Swagger UI](http://localhost:8080/swagger-ui.html)에서 기능 태그·요약·설명·응답 상태를 확인합니다.
3. [OpenAPI JSON](http://localhost:8080/v3/api-docs)의 `paths`에서 경로·메서드·응답 스키마·본문 유무가 명세와 일치하는지 확인합니다.
