# UNIPIE-BE

UNIPIE(유니파이)는 대학생을 위한 팀플 협업 서비스입니다. 학교 이메일로 인증하고 초대 링크로 팀방에 합류해, 연락처를 공유하지 않고도 팀원과 소통하고 일정과 자료를 관리할 수 있습니다. 이 저장소는 유니파이의 백엔드입니다.

## 백엔드 팀원

- 김한결 · [@koreanpaste](https://github.com/koreanpaste)
- 강현우 · [@WooDDANG](https://github.com/WooDDANG)
- 나명준 · [@Nanajun22](https://github.com/Nanajun22)
- 임지현 · [@ji-hyeon-im](https://github.com/ji-hyeon-im)

## 주요 기능 계획

- **팀방과 초대** · 학교 이메일 인증, 초대 링크로 팀원 합류
- **팀 협업** · 팀 채팅, 캘린더에서 회의 시간 투표, 게시판으로 자료 공유
- **진행 현황** · 담당 역할에 결과물을 등록하면 완료 상태가 자동으로 갱신되고, 마감이 가까워지면 알림 발송
- **팀방 보관** · 종료된 팀방을 읽기 전용으로 보관하고 자료와 회의록을 다시 열람

## 기술 스택

Java 21 · Spring Boot 4.1.2 · Spring MVC · Spring Data JPA · MySQL · Gradle 9.7.1

## 로컬 실행

Java 21 JDK와 MySQL을 설치하고 사용할 데이터베이스를 생성합니다. 접속 정보는 환경 변수로 설정합니다.

```bash
export DB_URL='jdbc:mysql://localhost:3306/unipie'
export DB_USERNAME='사용자명'
export DB_PASSWORD='비밀번호'
```

이후 저장소 루트에서 실행합니다.

```bash
./gradlew bootRun
```

기본 포트는 `8080`입니다.
Swagger UI는 실행 후 http://localhost:8080/swagger-ui.html 에서 확인할 수 있습니다.

## 빌드 및 테스트

```bash
./gradlew build
```

`build`는 테스트와 Checkstyle, PMD, Spotless 검사를 실행합니다. 코드 형식을 자동으로 수정하려면 `./gradlew spotlessApply`를 실행합니다. JPA는 스키마를 자동 생성하거나 변경하지 않고 검증합니다.

알림함, 캘린더, 마이페이지 HTTP 통합 테스트는 별도 테스트용 빈 MySQL 데이터베이스에서 실행합니다. 위 DB 환경 변수에 테스트용 접속 정보를 설정하면 Flyway가 스키마를 만들고 테스트가 데이터를 등록합니다.

```bash
UNIPIE_API_TEST_DB=true ./gradlew test --tests '*AssignedApiTest'
```

담당 API의 Spring Security principal은 인증된 회원의 `Long memberId`입니다. Bearer 토큰 검증 필터는 로그인 모듈에서 연동하며, 통합 테스트에서는 인증된 principal을 주입합니다.

GitHub Actions는 `main` 대상 PR을 열거나 다시 열 때, PR에 새 커밋을 올릴 때, 그리고 머지로 `main`이 갱신될 때 Gradle 빌드를 실행합니다.

기여 방법은 [GitHub 기여 가이드](docs/CONTRIBUTING.md)를 참고합니다.

패키지 구조와 계층별 구현 기준은 [백엔드 구현 컨벤션](docs/backend-conventions.md)을 참고합니다.
