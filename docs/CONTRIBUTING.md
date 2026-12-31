# 기여 가이드

## 브랜치 전략

- **일반 작업**: 최신 `develop`에서 `feat/12-team-invite`, `fix/login-error`, `chore/quality-rules`처럼 작업 브랜치를 분기하고 `develop`으로 PR을 올립니다. 추적할 작업은 GitHub 이슈에 등록합니다.
- **운영 배포**: `develop`에 통합해 스테이징에서 검증한 뒤 `develop`에서 `main`으로 PR을 올립니다.
- **운영 긴급 수정**: 최신 `main`에서 `hotfix/*`를 분기해 `main`으로 PR을 올리고, 병합 후 `main`에서 `develop`으로 동기화 PR을 올립니다.

## 로컬 검증

Java 21·MySQL 준비는 [로컬 실행 가이드](local-run.md)를 참고합니다. 자격 증명과 비밀값은 커밋하지 않고 환경 변수로 주입합니다.

```sh
./gradlew spotlessApply
./gradlew build
```

변경과 관련된 검증을 실행하고 결과를 PR에 기록합니다.

## 커밋

[커밋 템플릿](../.gitmessage.txt)과 Conventional Commits를 따릅니다. `type`과 선택적 `scope`는 영문, 설명은 한국어로 간결하게 작성합니다(예: `feat(team): 팀방 초대 기능 추가`). 필요하면 본문에 변경 이유를, 꼬리말에 이슈 번호를 적습니다.

클론당 1회 Node.js 24 환경에서 커밋 훅과 템플릿을 활성화합니다.

```sh
npm install
git config --local commit.template .gitmessage.txt
```

## Pull Request

- `develop`과 `main`은 PR로만 병합하며, 병합 전 `build`와 `conventions` CI 체크를 모두 통과해야 합니다.
- PR 제목은 커밋과 같은 Conventional Commits 형식을 사용합니다.
- CLI나 에이전트로 PR을 열 때도 [PR 템플릿](../.github/pull_request_template.md)의 필수 항목(개요, 변경 사항, 검증 결과, `Merge Danger`의 `Door`(`two-way`/`one-way`)·`Blast Radius`, API·DB 마이그레이션 여부, 연계 이슈 `Closes #123`)을 빠짐없이 작성합니다.
- 백엔드 팀원이 바뀌면 [README.md](../README.md)의 팀원 목록과 [CODEOWNERS](../.github/CODEOWNERS)를 함께 갱신합니다.
