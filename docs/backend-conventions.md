# 백엔드 구현 컨벤션

팀 리뷰용 초안입니다. 예시 타입명은 구현 컨벤션을 설명하기 위한 것이며, 엔드포인트의 HTTP 계약은 [도메인별 API 명세](https://github.com/Leets-Official/UNIPIE-BE/pull/5)에서 확정합니다.

## 구현 원칙

- 신규 코드를 작성하기 전에 인접 도메인의 구현과 해당 API 명세를 확인합니다.
- 기존 구현을 재사용하고, 명세에 정의된 동작과 필드 범위에서 변경합니다.
- 인터페이스, 래퍼, 유틸리티는 실제 사용처가 요구할 때 추가합니다. 리팩토링은 작업에 필요한 범위에서 수행합니다.
- API 변경 시 관련 명세와 테스트를 함께 수정하고 Gradle 검증을 실행합니다.
- 아래 예시는 계층별 책임과 호출 흐름의 기준으로 참고합니다. 타입과 매핑은 실제 인증 구성, 엔티티, API 명세에 맞춥니다.

## 패키지와 이름

`com.unipie.backend` 아래에 `member`, `teamroom`, `board`처럼 기능별 패키지를 둡니다. 각 기능에 필요한 `controller`, `dto`, `service`, `entity`, `repository`를 그 아래에 둡니다. 공통 설정과 예외 처리에는 루트의 `config`, `error` 패키지를 사용합니다. 여러 계층에서 공유하는 도메인 enum은 해당 도메인의 `enums` 패키지에 둡니다.

| 계층 | 이름 예시 | 역할 |
| --- | --- | --- |
| Controller | `MemberProfileController` | HTTP 요청 바인딩, 서비스 호출, HTTP 응답 구성 |
| DTO | `UpdateProfileRequest`, `ProfileResponse` | API 요청과 응답의 필드 및 타입 정의 |
| Service | `MemberService` | 유스케이스 실행, 리소스 접근 권한 확인, 트랜잭션 관리 |
| Entity | `Member` | 영속 상태와 상태 변경 규칙 표현 |
| Repository | `MemberRepository` | 엔티티 조회와 저장 |

- 다른 도메인의 데이터를 조회할 때는 해당 도메인의 Repository를 사용할 수 있습니다.
- 다른 도메인의 비즈니스 상태를 바꿀 때는 해당 도메인의 Service를 호출합니다. 조회한 엔티티를 직접 변경하는 경우도 같은 기준을 적용합니다.
- 여러 도메인에 걸친 작업은 그 유스케이스를 담당하는 Service에서 조율합니다. Service 간 의존성은 순환하지 않도록 구성합니다.

## Controller와 DTO

- `@RestController`와 생성자 주입을 사용합니다. 클래스의 `@RequestMapping`에 `/api/v1`을 포함한 공통 경로를 두고, 메서드에 `@GetMapping`, `@PatchMapping` 등 HTTP 메서드별 매핑을 선언합니다.
- Controller는 요청을 바인딩하고 Service를 호출한 뒤 HTTP 상태, 헤더, 본문을 구성합니다. 비즈니스 규칙과 데이터 접근은 Service에 위임합니다.
- 요청과 응답은 별도 타입으로 정의하고 각각 `Request`, `Response`를 붙입니다. API DTO는 Java `record`를 기본으로 사용하고 입력 제약은 Bean Validation으로 선언합니다. 부분 수정처럼 별도 바인딩이 필요한 경우 `class`를 사용할 수 있습니다.
- Controller는 요청 DTO에서 유스케이스에 필요한 입력을 전달합니다. Service는 조회·변경 결과에서 응답 DTO를 구성하며, 연관 데이터가 필요하면 트랜잭션 안에서 가져와 변환합니다. 단순 필드 매핑은 DTO의 팩터리 메서드로 옮길 수 있습니다. Entity를 API 응답으로 직접 반환하지 않습니다.
- JSON 필드명, 필수 여부, `null` 허용 여부는 API 명세와 일치시킵니다. 부분 수정에서 필드 생략, 명시적 `null`, 값 전달의 의미가 다르면 명세와 바인딩에서 차이를 보존합니다. `false`와 필드 생략도 구분합니다.

### 프로필 수정 예시

마이페이지 API 명세 초안의 `PATCH /api/v1/me`를 예로 듭니다. 마이페이지는 UI 메뉴 이름이며, 프로필 조회와 수정은 회원 도메인의 유스케이스로 배치합니다. 아래 트리는 배치 예시입니다. 코드는 핵심 부분만 보여 주며 import, 전체 엔티티 매핑, 보안 및 검증 설정은 생략합니다. Controller에서는 Spring Security가 인증 principal을 `Long`으로 제공한다고 가정합니다.

```text
com.unipie.backend
├── member
│   ├── controller/MemberProfileController.java
│   ├── dto/UpdateProfileRequest.java
│   ├── dto/ProfileResponse.java
│   ├── entity/Member.java
│   ├── repository/MemberRepository.java
│   └── service/MemberService.java
├── config
└── error
```

#### Controller

인증된 사용자 ID와 검증된 요청을 Service에 전달하고, 성공 시 본문 없이 `204`를 반환합니다.

```java
@RestController
@RequestMapping("/api/v1/me")
public class MemberProfileController {

    private final MemberService memberService;

    public MemberProfileController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PatchMapping
    public ResponseEntity<Void> updateProfile(
            @AuthenticationPrincipal Long memberId,
            @Valid @RequestBody UpdateProfileRequest request) {
        memberService.updateProfile(memberId, request);
        return ResponseEntity.noContent().build();
    }
}
```

피할 구현은 Repository 직접 호출, 비즈니스 규칙 처리, 공통 예외를 처리하는 개별 `try-catch`입니다.

#### DTO

일반 요청은 문의 접수처럼 별도 바인딩 없이 필수값을 선언합니다.

```java
public record CreateInquiryRequest(
        @NotBlank String title,
        @NotBlank String message) {}
```

프로필 수정은 부분 수정의 예외입니다. `UpdateProfileRequest`는 별도 바인딩에서 허용된 필드와 JSON 타입을 확인하고, 명시적 `null`은 거부합니다. Service에 전달되는 DTO에서 `contactPhone()`과 `chatPushEnabled()`의 `null`은 필드 생략을 뜻합니다. 연락처는 하이픈을 제거한 뒤 검증하고, 알림 설정의 `false`는 전달된 값으로 유지합니다.

조회 응답은 다음처럼 정의합니다.

```java
public record ProfileResponse(
        String name,
        String school,
        String department,
        String contactPhone,
        boolean chatPushEnabled) {}
```

피할 구현은 원시 타입 `boolean`으로 생략과 `false`를 합치거나, 명시적 `null`을 생략과 같은 동작으로 처리하는 것입니다.

## 검증과 인증·인가

| 계층 | 검증 책임 |
| --- | --- |
| DTO | 필수값, 길이, 입력 형식 |
| Security | 인증 및 로그인 여부나 공통 역할에 따른 기본 접근 제어 |
| Service | 리소스 소유권, 팀방 내 역할, 유스케이스 실행 조건 |
| Entity | 상태 전이 규칙과 도메인 불변 조건 |
| DB | `UNIQUE`, `FK`, `NOT NULL` 등 데이터 무결성 |

- 로그인 사용자의 ID는 Security가 검증한 principal에서 가져옵니다. Controller는 해당 ID를 Service에 명시적으로 전달합니다. 요청 본문이나 경로의 ID는 대상 리소스를 식별하는 데 사용합니다.
- 기능별 권한 조건은 API 명세의 **인증 · 권한**에 기록합니다. 리소스별 권한은 Service 유스케이스 호출 시 적용되도록 Service 메서드 내부 또는 해당 메서드에 적용한 메서드 보안에서 확인합니다.
- 투표를 마감하는 경우 Service는 요청자의 마감 권한을 확인하고, Entity는 현재 상태에서 마감으로 전이할 수 있는지 보장합니다.

## Service와 Entity

- Service는 비즈니스 작업을 실행하고 트랜잭션 경계를 관리합니다. 함께 성공해야 하는 쓰기는 하나의 `@Transactional`로 묶고, 조회 전용 트랜잭션에는 `readOnly = true`를 사용합니다.
- Entity는 생성자나 정적 팩터리 메서드에서 필수값과 초기 상태를 정합니다. JPA용 기본 생성자는 `protected`로 둡니다.
- 클래스 수준의 `@Setter`, `@Data`는 사용하지 않습니다. 상태 변경은 `member.updateContactPhone(phone)`, `member.changeChatPushSetting(false)`처럼 의도가 드러나는 메서드로 수행합니다.
- 연관관계는 객체 탐색이나 상태 관리에 필요한 경우에 매핑합니다. 연관관계의 기본 조회 전략은 `LAZY`로 설정합니다.

### 프로필 수정 예시

#### Service

인증된 ID로 본인의 Entity를 조회하고, 전달된 값만 한 트랜잭션에서 변경합니다. `MemberNotFoundException`은 공통 예외 처리에 연결할 예시 타입입니다.

```java
@Service
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional
    public void updateProfile(Long memberId, UpdateProfileRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(MemberNotFoundException::new);

        if (request.contactPhone() != null) {
            member.updateContactPhone(request.contactPhone());
        }

        if (request.chatPushEnabled() != null) {
            member.changeChatPushSetting(request.chatPushEnabled());
        }
    }
}
```

피할 구현은 `ResponseEntity` 반환, HTTP 상태 코드 처리, 트랜잭션이 관리 중인 Entity에 대한 불필요한 `save()` 호출입니다.

#### Entity

프로필과 관련된 필드와 변경 메서드만 발췌했습니다. 연락처 저장 형식은 Entity에서도 확인합니다.

```java
@Entity
public class Member {

    @Id
    private Long id;

    private String contactPhone;
    private boolean chatPushEnabled = true;

    protected Member() {}

    public void updateContactPhone(String phone) {
        if (phone == null || !phone.matches("010[0-9]{8}")) {
            throw new IllegalArgumentException("연락처 형식이 올바르지 않습니다.");
        }
        contactPhone = phone;
    }

    public void changeChatPushSetting(boolean enabled) {
        chatPushEnabled = enabled;
    }
}
```

피할 구현은 클래스 수준의 `@Data`나 `@Setter`로 모든 필드의 변경을 공개하는 방식입니다.

## Repository와 조회 전략

- Repository는 관리하는 엔티티 이름에 `Repository`를 붙이고 `JpaRepository<엔티티, ID 타입>`을 확장합니다.
- 단순 조건에는 `findByEmail`처럼 엔티티 속성명을 따르는 파생 쿼리를 사용합니다. 조건이나 조인 의도가 메서드 이름으로 드러나기 어려우면 `@Query`를 사용합니다.
- 목록을 조회할 때 항목별 연관 데이터 접근이 추가 쿼리를 반복하는지 확인합니다. 필요한 데이터에 맞춰 DTO projection, fetch join, `@EntityGraph` 등을 선택합니다. 컬렉션 조회와 페이지네이션을 함께 쓰는 경우 페이지 크기와 실제 쿼리를 검증합니다.

### 프로필 수정 예시

Service는 `JpaRepository`가 제공하는 `findById`를 사용합니다. Repository에는 데이터 접근에 필요한 메서드를 추가합니다.

```java
public interface MemberRepository extends JpaRepository<Member, Long> {}
```

`findByIdAndMemberId(Long id, Long memberId)`처럼 조회 범위를 좁히는 조건은 Repository에 둘 수 있습니다. 어떤 사용자에게 어떤 범위를 허용할지 결정하는 정책은 Service가 관리합니다.

## 공통 예외 처리

JSON 응답 본문은 [API 공통 응답](api/common-response.md)을 따릅니다.

- 비즈니스 예외에는 명시적인 오류 코드를 사용합니다. Service는 예외를 던지고, `error` 패키지의 `@RestControllerAdvice`가 API 명세에 맞는 상태 코드와 본문을 구성합니다. Controller의 반복적인 `try-catch`는 공통 처리로 모읍니다.
- MVC에 진입하기 전에 발생한 인증·인가 실패는 Security의 `AuthenticationEntryPoint`와 `AccessDeniedHandler`에서 같은 응답 형식으로 처리합니다.
- 예상하지 못한 예외는 서버에서 기록하고 외부에는 일반화된 오류 메시지를 반환합니다. 스택 트레이스, SQL, 내부 예외 메시지는 응답에 포함하지 않습니다.

프로필 수정의 JSON 바인딩 오류와 Bean Validation 오류는 `400 INVALID_INPUT_VALUE`로 변환합니다. 인증 실패는 `401 UNAUTHENTICATED`로 처리합니다.

## API 설계

- API는 리소스와 책임을 기준으로 설계합니다. 하나의 API가 여러 Function-ID를 처리할 수 있으며, 명세에 해당 ID를 함께 기록합니다.
- 같은 리소스의 부분 수정은 가능한 한 하나의 `PATCH`로 제공하고 수정 가능한 필드와 제약을 명시합니다. 독립적인 생명주기나 비즈니스 규칙을 가진 작업은 별도 API로 둡니다.

## DB 변경

- 운영 스키마 변경은 버전 관리되는 마이그레이션으로 적용합니다. JPA는 스키마 검증에 사용하고 운영 환경에서 자동 스키마 변경을 사용하지 않습니다.
- 애플리케이션 검증과 DB 제약조건을 함께 사용해 데이터 무결성을 지킵니다. 중복 생성과 상태 변경 충돌이 가능한 작업은 유니크 제약, 조건부 갱신, 잠금 등 작업에 맞는 수단으로 동시 요청을 처리합니다.

## 테스트와 PR 검증

| 범위 | 확인할 동작 |
| --- | --- |
| Service | 핵심 비즈니스 규칙, 허용·거부되는 권한, 상태 전이 |
| Controller | 입력 유효성, HTTP 상태 코드, 응답 구조 |
| Repository | 복잡한 조회 결과와 실제 DB에서의 제약조건 |
| 버그 수정 | 수정 전에는 실패하고 수정 후에는 통과하는 회귀 테스트 |

- 테스트는 변경으로 영향받는 규칙과 실패 경로를 중심으로 작성합니다.
- API를 변경했다면 관련 Function-ID의 명세와 실제 경로, 요청·응답, 오류 처리, 권한이 일치하는지 확인합니다.
- Swagger에 표시할 기능 태그, 엔드포인트 설명과 응답 상태는 [Swagger 작성 가이드](swagger-conventions.md)를 따릅니다.
- DB를 변경했다면 기존 데이터가 있는 스키마에 마이그레이션을 적용하고 제약조건과 애플리케이션의 스키마 검증을 확인합니다.
- 구현을 변경했다면 [기여 가이드](CONTRIBUTING.md)의 Gradle 검증을 실행하고 테스트 및 DB 검증 결과를 PR에 기록합니다.

프로필 수정 예시에서는 하이픈 제거 후의 연락처 검증, `false` 처리, 빈 객체 요청, 명시적 `null`과 알 수 없는 필드 및 잘못된 타입의 거부를 확인합니다. 두 필드 중 하나가 유효하지 않은 요청에서 기존 데이터가 바뀌지 않는지도 검증합니다.

### 자동 검증과 코드 리뷰

도구별 역할과 실행 방법은 [코드 품질 및 자동 검증 컨벤션](code-quality-conventions.md)를 참고합니다.

코드 리뷰에서는 도메인 소유권, 기능별 권한 정책, API 계약, 조회 전략이 변경 의도에 맞는지 확인합니다.