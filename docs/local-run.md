# 백엔드 로컬 실행 가이드

## Java와 MySQL 준비

Java 21과 MySQL 8.4를 준비합니다. 저장소 루트에서 `java -version`을 실행해 Java 21이 선택돼 있는지 확인합니다.

MySQL에 로컬 전용 데이터베이스와 계정을 준비합니다. 앱이 처음 시작되면 Flyway가 테이블을 만들고, 이후 기동부터는 이미 적용한 마이그레이션을 기록으로 확인합니다. 따라서 로컬 계정에는 해당 데이터베이스의 테이블을 생성하고 변경할 권한이 필요합니다.

## 터미널에서 실행

아래 예시의 주소, 포트, 데이터베이스 이름과 접속 정보를 본인의 로컬 MySQL 환경에 맞춥니다.

```bash
export DB_URL='jdbc:mysql://127.0.0.1:3306/unipie'
export DB_USERNAME='로컬_사용자명'
export DB_PASSWORD='로컬_비밀번호'

./gradlew bootRun
```

`Started UnipieApplication` 로그가 나오면 기본 포트 `8080`에서 앱이 실행 중입니다.

## VS Code에서 실행

1. 저장소 루트를 VS Code로 열고 Java 프로젝트 가져오기가 끝날 때까지 기다립니다.
2. 저장소 루트에 `.env`를 만들고 위 터미널 예시의 세 환경 변수를 `KEY=VALUE` 형식으로 입력합니다. `export`는 생략합니다.
3. `.vscode/launch.json`에 아래 실행 설정을 추가하고 **Run and Debug**에서 **UNIPIE 백엔드**를 선택한 뒤 `F5`를 누릅니다.

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "request": "launch",
      "name": "UNIPIE 백엔드",
      "mainClass": "com.unipie.backend.UnipieApplication",
      "cwd": "${workspaceFolder}",
      "envFile": "${workspaceFolder}/.env"
    }
  ]
}
```

`.env`에는 각자의 로컬 접속 정보가 들어가므로 Git에 추가하지 않습니다.

## DB 통합 테스트 실행

알림함·캘린더·마이페이지 HTTP 통합 테스트는 별도 테스트용 빈 MySQL 데이터베이스에서 실행합니다. 테스트용 DB 접속 정보를 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`에 설정한 뒤 실행하면 Flyway가 스키마를 생성하고 테스트가 데이터를 등록합니다.

```bash
UNIPIE_API_TEST_DB=true ./gradlew test --tests '*AssignedApiTest'
```

## Swagger 확인과 실행 오류 해결

- 앱 기동 후 [Swagger UI](http://localhost:8080/swagger-ui.html)에서 API 목록을, [OpenAPI JSON](http://localhost:8080/v3/api-docs)에서 생성된 명세를 확인합니다.
- `'url' must start with "jdbc"`가 나오면 실행 환경에 `DB_URL`이 전달됐는지, 값이 `jdbc:mysql://`로 시작하는지 확인합니다.
- `The project 'UNIPIE_BE' is not a valid java project`가 나오면 실행 설정의 `projectName`을 제거하고 Gradle 프로젝트 가져오기가 끝난 뒤 다시 실행합니다.
- 내 프로필처럼 로그인이 필요한 API의 `401 UNAUTHENTICATED`는 요청에 인증된 사용자 정보가 없다는 뜻입니다. Swagger 페이지를 열 수 있는지 확인하려면 UI 또는 OpenAPI JSON 주소에 접속합니다.
