# 코드 품질 및 자동 검증 컨벤션

Java 코드의 포맷, 정적 작성 규칙, 아키텍처 제약과 기능 동작을 로컬과 CI에서 같은 Gradle 태스크로 검증합니다. 구현 기준은 [백엔드 구현 컨벤션](backend-conventions.md)을 따르며, 개별 규칙의 단일 원천은 아래 설정 파일과 테스트 코드입니다.

## 도구와 실행 명령

저장소 루트에서 실행합니다.

| 도구 | 담당 역할과 설정 위치 | 실행 명령 |
| --- | --- | --- |
| Spotless | Palantir Java Format 적용 및 미사용 import 정리 ([build.gradle](../build.gradle)) | 검사 `./gradlew spotlessCheck`, 적용 `./gradlew spotlessApply` |
| Checkstyle | 네이밍(패키지·타입·메서드·상수·필드·변수), import 위생, `NeedBraces` 검사 ([checkstyle.xml](../config/checkstyle/checkstyle.xml)) | `./gradlew checkstyleMain checkstyleTest` |
| PMD | `errorprone`(SLF4J 포맷·로거 선언 포함) 및 `SystemPrintln`·`AvoidPrintStackTrace` 검사 ([ruleset.xml](../config/pmd/ruleset.xml), [build.gradle](../build.gradle)) | `./gradlew pmdMain pmdTest` |
| ArchUnit | 계층 의존성, 로깅·주입 위생, 계층 위치·접미사, `/api/v1`·kebab-case·Swagger 계약, Entity 보호·노출 금지 검사 ([ArchitectureTest.java](../src/test/java/com/unipie/backend/ArchitectureTest.java)) | `./gradlew test --tests com.unipie.backend.ArchitectureTest` |
| Gradle Test | JUnit 기능·규칙·아키텍처·Logback 설정 검증 (DB 통합 테스트는 [로컬 실행 가이드](local-run.md) 참고) | `./gradlew test` |
| Gradle Build | 빌드와 위 모든 품질 검사를 한 번에 실행 | `./gradlew build` |

## CI와 실패 대응

- [ci.yml](../.github/workflows/ci.yml)은 `main`·`develop` 대상 PR과 두 브랜치의 푸시에서 Java 21로 `./gradlew build`를 실행합니다.
- 검사 실패 시 로그·보고서에서 원인을 확인하고 **구현을 규칙에 맞게 수정**합니다. 통과를 위해 규칙을 완화하거나 테스트를 비활성화·삭제하거나 임의 `@SuppressWarnings`를 추가하지 않습니다.
- 재현 가능한 오탐이나 도구 호환성 문제로 예외가 불가피하면 근거와 최소 적용 범위를 PR에 기록하고 리뷰에서 합의합니다.

## 규칙 변경

- 품질 규칙 변경은 기능 변경과 구분해 별도 PR로 올리고 변경 이유·영향 범위·검증 결과를 기록합니다.
- 규칙은 Gradle, Checkstyle·PMD 설정, ArchUnit 테스트에서 변경하며, 적용 범위·명령·CI 동작이 바뀌면 이 문서와 관련 가이드도 함께 갱신합니다.
