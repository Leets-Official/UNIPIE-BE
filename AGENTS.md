# Project Instructions

## Context Pointers

Read only the doc matching your task before editing:

- **Git·커밋·PR·브랜치**: `docs/CONTRIBUTING.md`
- **에이전트 이슈·트리아지·도메인 용어**: `docs/agents/local-instructions.md` (로컬에 존재할 때만)
- **백엔드 구현·로깅·예외·테스트**: `docs/backend-conventions.md`
- **API 계약·Swagger**: `docs/swagger-conventions.md`, 해당 `docs/api/*.md`
- **품질 검사·실패 대응·규칙 변경**: `docs/code-quality-conventions.md`
- **로컬 실행·DB 통합 테스트**: `docs/local-run.md`

## Invariants

- Plain Java without Lombok: use constructor injection, explicit domain methods on entities, and SLF4J (`private static final Logger`, configured in `src/main/resources/logback-spring.xml`).
- Keep credentials and sensitive data (tokens, passwords, phone numbers) out of commits and logs; read runtime secrets from environment variables.
- Match `docs/api/*.md` contracts verbatim; update the spec, Swagger annotations, and tests together on any API change.

## Done Gate

Run `./gradlew spotlessApply && ./gradlew build` and leave it green (Spotless, Checkstyle, PMD, ArchUnit, JUnit). Fix failures in the implementation; keep rules, tests, and `@SuppressWarnings` intact.
