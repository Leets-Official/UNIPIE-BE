# GitHub 기여 가이드

유니파이 백엔드에 기여할 때 참고할 작업 흐름입니다. 브랜치 이름과 리뷰 방식은 팀에서 합의한 내용에 맞게 조정할 수 있습니다.

## 작업 시작

1. 작업할 내용과 범위를 GitHub Issue에 정리합니다.
2. 최신 `main`에서 작업 브랜치를 만듭니다.

```bash
git switch main
git pull origin main
git switch -c feat/이슈번호-작업명
```

브랜치 이름은 `feat/12-team-invite`, `fix/15-login-error`처럼 작업 유형과 내용을 알아볼 수 있게 작성합니다. Issue가 없다면 번호를 생략할 수 있습니다.

## 개발 및 검증

로컬 실행에 필요한 Java와 MySQL 설정은 [README](../README.md)를 참고합니다. 작업을 마친 뒤 코드 형식과 빌드를 확인합니다.

```bash
./gradlew spotlessApply
./gradlew build
```

`build`는 컴파일, 테스트, Spotless와 PMD 검사를 실행합니다. 변경한 동작에 맞는 테스트를 실행하고, API를 변경했다면 요청과 응답도 확인합니다. GitHub Actions는 push와 Pull Request에서 같은 빌드를 실행합니다.

DB 접속 정보와 API 키는 코드나 커밋에 포함하지 않습니다. 로컬 환경 변수는 README의 실행 방법을 참고합니다.

## 커밋 도구 설정

Node.js 24를 설치한 뒤 저장소 루트에서 다음 명령을 한 번 실행합니다. npm 설치 과정에서 Lefthook이 Git hook을 설치하고, Git 설정은 커밋 편집기에 템플릿을 표시합니다.

```bash
npm install
git config --local commit.template .gitmessage.txt
```

이후 `git commit`으로 편집기를 열면 템플릿이 표시됩니다. `git commit -m`을 사용할 때는 템플릿이 표시되지 않습니다. `commit-msg` hook은 commitlint로 커밋 메시지를 검사합니다.

커밋 메시지는 [커밋 템플릿](../.gitmessage.txt)의 형식에 맞춰 작성합니다. `-m`을 사용할 때도 제목 형식을 따르고, 변경 이유나 참고할 내용이 있으면 본문에 적습니다.

## 커밋과 push

변경 사항을 확인한 뒤 관련 파일을 커밋합니다.

```bash
git status
git diff
git add <변경한-파일>
git commit -m "feat(team): 팀방 초대 기능 추가"
git push -u origin feat/이슈번호-작업명
```

커밋 메시지는 Conventional Commits 형식을 사용합니다. 타입과 선택적인 scope는 원어로, 설명은 한국어로 작성합니다.

- `feat` · 기능 추가
- `fix` · 오류 수정
- `refactor` · 동작 변경 없는 코드 구조 개선
- `test` · 테스트 추가 또는 수정
- `docs` · 문서 변경
- `build` · 빌드 설정이나 의존성 변경
- `ci` · CI 설정 변경
- `chore` · 그 밖의 유지보수

## Pull Request

GitHub에서 작업 브랜치를 `main`으로 향하는 Pull Request로 생성합니다. 이전 Leets 프로젝트의 PR 구성처럼 다음 내용을 작성하면 리뷰어가 변경 사항을 파악하기 편합니다.

- 구현한 범위와 핵심 변경 사항
- 실행한 검증 명령과 결과
- 리뷰어가 살펴볼 부분과 남은 작업
- 관련 Issue 번호. PR 병합 시 Issue를 닫으려면 `Closes #12`처럼 작성

PR을 올린 뒤 GitHub Actions 결과를 확인하고 리뷰 의견을 반영합니다. 검사가 실패했다면 로그를 확인해 수정한 뒤 같은 브랜치에 다시 push합니다. 리뷰와 병합 방식은 팀의 합의에 따릅니다.

PR 제목에도 커밋과 같은 Conventional Commits 형식을 사용합니다. PR 본문은 [PR 템플릿](../.github/pull_request_template.md)에 맞춰 작성합니다. CLI나 에이전트로 PR을 생성할 때도 아래 제목을 그대로 사용하고 각 항목을 채웁니다.

- `Summary`에 변경 목적과 핵심 변경 사항을 작성합니다.
- `Evidence`에 실행한 검증과 결과를 적습니다. 검증하지 못한 항목은 그 이유를 적습니다.
- `Merge Danger`에 영향 범위와 변경을 되돌릴 수 있는지 적습니다.

CI는 PR 제목과 커밋 메시지 형식, 각 항목에 본문이 있는지 검사합니다.
