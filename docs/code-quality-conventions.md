# 코드 품질 및 자동 검증 컨벤션

## 기본 원칙

Java 코드의 포맷, 정적 작성 규칙, 계층 의존성과 기능 동작을 로컬과 CI에서 같은 Gradle 태스크로 검증합니다. 구현과 리뷰 기준은 [백엔드 구현 컨벤션](backend-conventions.md)을 따릅니다. 실제 검사 항목과 적용 범위는 아래 설정 파일과 테스트 코드에서 관리합니다.

## 도구와 실행 명령

저장소 루트에서 실행합니다.

| 도구 | 담당 역할과 설정 위치 | 실행 명령 |
| --- | --- | --- |
| Spotless | Java 코드에 Palantir Java Format을 적용하고 미사용 import를 정리합니다. [Gradle 설정](../build.gradle) | 검사 `./gradlew spotlessCheck`, 수정 `./gradlew spotlessApply` |
| Checkstyle | 메인·테스트 Java 코드의 이름과 와일드카드 import 등 작성 규칙을 검사합니다. [Checkstyle 설정](../config/checkstyle/checkstyle.xml) | `./gradlew checkstyleMain checkstyleTest` |
| PMD | 메인·테스트 Java 코드의 잠재적 결함과 유지보수 문제를 검사합니다. [Gradle 설정](../build.gradle) | `./gradlew pmdMain pmdTest` |
| ArchUnit | Controller의 Repository 직접 의존, Service의 서버 HTTP 계층 의존, 도메인 간 Service 순환 의존을 검사합니다. [ArchitectureTest](../src/test/java/com/unipie/backend/ArchitectureTest.java) | 전체 테스트 `./gradlew test`, 아키텍처 테스트만 `./gradlew test --tests com.unipie.backend.ArchitectureTest` |
| Gradle Test | JUnit으로 기능과 비즈니스 규칙을 검증합니다. DB 제약조건을 변경할 때는 실제 DB를 사용하는 통합 테스트로 확인합니다. [테스트 작성 범위](backend-conventions.md#테스트와-pr-검증) | `./gradlew test` |
| Gradle Build | 빌드와 모든 품질 검사를 함께 실행합니다. | `./gradlew build` |

## CI와 병합

[CI 워크플로](../.github/workflows/ci.yml)는 `main`과 `develop` 대상 PR 및 두 브랜치에 반영된 커밋에서 Java 21로 `./gradlew build`를 실행합니다. 실패한 태스크의 로그나 보고서에서 원인을 확인하고, 원인을 해결한 뒤 관련 검사를 다시 실행합니다. PR에는 검증 결과를 기록하고 병합 전에 `build`와 `conventions`가 통과했는지 확인합니다. [기여 가이드](CONTRIBUTING.md#pull-requests)

## 검사 예외

- 작업자와 코딩 에이전트는 검사 실패 원인을 먼저 확인하고 구현을 규칙에 맞게 수정합니다.
- 통과를 목적으로 규칙을 완화하거나 테스트를 삭제·비활성화하지 않습니다. `@SuppressWarnings`나 검사 대상 제외도 임의로 추가하지 않습니다.
- 재현 가능한 오탐이나 도구 호환성 문제로 예외가 필요하면 근거와 적용 범위를 PR에 기록하고 리뷰에서 합의합니다. 예외는 해당 규칙과 대상에만 적용합니다.

## 설정 변경

- 품질 규칙 변경은 기능 변경과 구분해 별도 PR에서 리뷰합니다. 변경 이유와 영향 범위, 검증 결과를 기록합니다.
- 실제 규칙은 Gradle, Checkstyle 설정 또는 테스트 코드에서 변경합니다. 적용 범위, 실행 명령, CI 동작이 달라지면 이 문서와 관련 가이드도 함께 갱신합니다.
