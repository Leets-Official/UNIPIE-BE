# 백엔드 구현 컨벤션

엔드포인트의 HTTP 계약은 [도메인별 API 명세](api/README.md)와 [API 공통 응답](api/common-response.md)을 단일 기준으로 삼습니다. 실제 계층 구성과 코딩 패턴은 저장소의 기존 구현([member](../src/main/java/com/unipie/backend/member/), [calendar](../src/main/java/com/unipie/backend/calendar/), [notification](../src/main/java/com/unipie/backend/notification/))을 참고합니다.

## 구현 원칙

- 신규 코드를 작성하기 전에 인접 도메인 구현과 해당 API 명세를 먼저 확인합니다.
- 기존 구현을 재사용하고 명세에 정의된 동작과 필드 범위 안에서 변경합니다.
- 인터페이스·래퍼·유틸리티는 실제 사용처가 요구할 때만 도입하고, 리팩토링은 작업에 필요한 범위로 한정합니다.
- API 변경 시 명세, [Swagger 어노테이션](swagger-conventions.md), 테스트를 함께 수정하고 [코드 품질 검증](code-quality-conventions.md)을 통과시킵니다.

## 패키지와 계층 협력

`com.unipie.backend` 아래에 도메인 패키지(`member`, `teamroom`, `board`, `calendar`, `notification` 등)를 두고, 각 도메인 아래에 `controller`, `dto`, `service`, `entity`, `repository`를 배치합니다. 공통 설정과 예외 처리는 루트의 `config`, `error` 패키지에 둡니다.

| 계층 | 이름 규칙 | 책임 |
| --- | --- | --- |
| Controller | `*Controller` | HTTP 요청 바인딩, Service 호출, HTTP 상태·헤더·본문 구성 |
| DTO | `*Request`, `*Response` | API 입출력 스키마와 입력 제약 정의 |
| Service | `*Service` | 유스케이스 실행, 리소스 권한 확인, 트랜잭션 경계 관리 |
| Entity | 도메인 명사 | 영속 상태, 상태 전이 규칙, 도메인 불변 조건 보장 |
| Repository | `*Repository` | `JpaRepository<엔티티, ID>` 기반 엔티티 조회·저장 |

- 다른 도메인의 **조회**에는 해당 도메인의 Repository를 직접 사용할 수 있습니다.
- 다른 도메인의 **상태 변경**은 해당 도메인의 Service를 통해 수행합니다(조회한 타 도메인 엔티티의 직접 변경 포함).
- 여러 도메인에 걸친 유스케이스는 담당 Service가 조율하며 도메인 간 Service 순환 의존을 만들지 않습니다.

## Controller와 DTO

- `@RestController`와 생성자 주입을 사용합니다(Lombok 미사용, 필드 주입 금지).
- 클래스 `@RequestMapping`은 `/api/v1`로 시작하고, 모든 정적 경로 세그먼트는 kebab-case, 경로 변수는 `{camelCase}`로 작성합니다.
- 요청·응답 DTO는 Java `record`와 Bean Validation을 기본으로 사용합니다.
- JSON 필드명, 필수 여부, `null` 허용 여부는 API 명세와 일치시킵니다. 부분 수정(`PATCH`)에서 필드 생략·명시적 `null`·`false`의 의미가 다르면 커스텀 바인딩([UpdateProfileRequest.java](../src/main/java/com/unipie/backend/member/dto/UpdateProfileRequest.java))으로 차이를 보존합니다.
- Service가 트랜잭션 안에서 필요한 연관 데이터를 읽어 응답 DTO로 변환합니다. 엔드포인트 반환 타입(제네릭 포함)과 파라미터에 `@Entity`를 직접 노출하지 않습니다.

## 검증과 인증·인가

| 계층 | 검증 책임 |
| --- | --- |
| DTO | 필수값, 길이, 입력 형식 |
| Security | 인증 여부와 공통 역할 기반 접근 제어 |
| Service | 리소스 소유권, 팀방 내 역할, 유스케이스 실행 조건 |
| Entity | 상태 전이 규칙과 도메인 불변 조건 |
| DB | `UNIQUE`, `FK`, `NOT NULL` 등 데이터 무결성 |

- 로그인 사용자 ID는 Security가 검증한 `@AuthenticationPrincipal Long memberId`에서 꺼내 Service에 명시적으로 전달합니다. 경로·본문 ID는 대상 리소스 식별에만 사용합니다.
- 기능별 권한 조건은 API 명세의 **인증 · 권한**을 따르며, Service 유스케이스 호출 시점에 반드시 검증합니다.

## Service와 Entity

- 함께 성공해야 하는 쓰기는 하나의 `@Transactional`로 묶고, 조회 전용 트랜잭션에는 `@Transactional(readOnly = true)`를 선언합니다.
- 트랜잭션 안에서 관리 중인 엔티티는 변경 감지로 반영하고 불필요한 `save()` 호출을 생략합니다.
- Entity는 생성자나 정적 팩터리 메서드에서 필수값과 초기 상태를 설정하고, JPA용 `protected` 기본 생성자와 `snake_case` `@Table(name = "...")`을 명시합니다.
- 상태 변경은 `member.changePhone(phone)`처럼 도메인 의도가 드러나는 메서드로 수행합니다(`set*` 메서드·`@Setter`·`@Data` 금지).
- 연관관계는 객체 탐색이나 상태 관리가 필요할 때만 매핑하고 기본 조회 전략은 `FetchType.LAZY`를 사용합니다.

## Repository와 조회 전략

- 단순 조건은 파생 쿼리(`findByEmail` 등), 조건·조인 의도가 길어지면 `@Query`를 사용합니다.
- 목록 조회 시 N+1 추가 쿼리가 발생하지 않도록 DTO projection, fetch join, `@EntityGraph` 중 상황에 맞는 전략을 선택하고, 컬렉션 조회와 페이지네이션을 함께 쓸 때는 실제 쿼리와 페이지 크기를 검증합니다.
- 조회 범위를 좁히는 조건(`findByIdAndMemberId` 등)은 Repository에 두되, 누구에게 어떤 범위를 허용할지 결정하는 권한 정책은 Service가 가집니다.

## 공통 예외 처리

- JSON 오류 본문은 [API 공통 응답](api/common-response.md)을 따릅니다.
- 비즈니스 오류는 명시적 오류 코드(`ApiError` · `ApiException`)로 던지고 [ApiExceptionHandler.java](../src/main/java/com/unipie/backend/error/ApiExceptionHandler.java)에서 HTTP 상태와 응답 본문을 구성합니다.
- MVC 진입 전 인증·인가 실패는 Security의 `AuthenticationEntryPoint`와 `AccessDeniedHandler`가 같은 응답 형식으로 처리합니다.
- 예기치 않은 예외는 서버 로그에만 기록하고 외부 응답에는 스택 트레이스·SQL·내부 예외 메시지를 노출하지 않습니다.

## 로깅

- **SLF4J + Logback**을 사용하며 출력 포맷과 프로파일별 레벨은 [logback-spring.xml](../src/main/resources/logback-spring.xml)에서 관리합니다(`Asia/Seoul` ISO-8601 타임스탬프, MDC `requestId`, `local` 프로파일 `com.unipie.backend` `DEBUG`, 기본·`prod` 프로파일 `INFO`, `prod` ANSI 색상 미사용).
- 모든 API 요청은 [HttpRequestLoggingFilter.java](../src/main/java/com/unipie/backend/config/HttpRequestLoggingFilter.java)에서 `X-Request-Id` 발급·검증, MDC `requestId` 전파·정리, 상태별 액세스 로그(`2xx/3xx` `INFO`, `4xx` `WARN`, `5xx` `ERROR`)를 자동 기록합니다(쿼리스트링·인증 헤더·본문은 기록하지 않음).
- 애플리케이션 코드는 `private static final Logger` (`org.slf4j.Logger`, `LoggerFactory.getLogger(현재클래스.class)`)만 사용하며 Logback·Log4j·Commons Logging·JBoss Logging·`java.util.logging`·표준 스트림(`System.out`/`err`)·`printStackTrace()`를 직접 사용하지 않습니다.
- 문자열 연결 대신 SLF4J `{}` 플레이스홀더를 사용합니다.
- 로그 레벨 기준:
  - `ERROR`: 즉시 대응이 필요한 서버 오류, DB 접근 실패, 외부 연동 장애
  - `WARN`: 처리·차단됐지만 추적이 필요한 비정상 입력, 재시도, 외부 응답 지연
  - `INFO`: 애플리케이션 기동, 주요 상태 전이, 배치 실행 등 운영 핵심 이벤트
  - `DEBUG`: 로컬·개발 디버깅용 상세 흐름
- 인증 토큰, 리프레시 토큰, 비밀번호, 연락처 등 민감정보는 로그에 기록하지 않으며, 전역 예외 처리기가 기록하는 예외를 하위 계층에서 중복 로깅하지 않습니다.

## API 설계와 DB 변경

- API는 리소스와 책임을 기준으로 설계합니다. 같은 리소스의 부분 수정은 가능한 한 하나의 `PATCH`로 모으고, 독립된 생명주기·규칙을 가진 동작은 별도 API로 분리합니다.
- 스키마 변경은 Flyway 마이그레이션(`src/main/resources/db/migration/`)으로 관리하고, JPA는 `ddl-auto: validate`로 검증만 수행합니다.
- 중복 생성이나 상태 변경 충돌 가능성이 있는 작업은 DB 유니크 제약·조건부 갱신·잠금 등 적절한 동시성 수단을 함께 적용합니다.

## 테스트와 검증

| 범위 | 확인할 동작 |
| --- | --- |
| Service | 핵심 비즈니스 규칙, 허용·거부 권한, 상태 전이 |
| Controller | 입력 유효성, HTTP 상태 코드, 응답 구조 |
| Repository | 복잡한 조회 결과, 실제 DB 제약조건 |
| 버그 수정 | 수정 전 실패하고 수정 후 통과하는 회귀 테스트 |

- 변경으로 영향받는 규칙과 실패 경로를 중심으로 테스트를 작성합니다.
- DB 스키마를 바꿨다면 기존 데이터가 있는 스키마에 마이그레이션을 적용해 제약조건과 JPA 검증을 확인합니다.
- 작업 완료 전 [기여 가이드](CONTRIBUTING.md)와 [코드 품질 컨벤션](code-quality-conventions.md)의 Gradle 검증을 통과시키고 결과를 PR에 기록합니다.
