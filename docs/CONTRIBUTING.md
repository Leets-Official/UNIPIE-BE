# Contributing

## 브랜치 전략

- **일반 작업**은 최신 `develop`에서 `feat/12-team-invite`, `fix/login-error` 같은 브랜치를 만들어 진행하고, `develop`으로 PR을 올립니다. 팀에서 추적할 작업은 GitHub 이슈에 등록합니다.
- **운영 배포**는 `develop`에 통합한 변경을 스테이징에서 검증한 뒤 `develop`에서 `main`으로 PR을 올려 진행합니다.
- **운영 긴급 수정**은 최신 `main`에서 `hotfix/*`를 분기해 `main`으로 PR을 올립니다. 병합 후 `main`에서 `develop`으로 동기화 PR을 올려 수정 사항을 반영합니다.

## 로컬 검증

See the [README](../README.md) for Java and MySQL setup. Keep credentials out of commits.

```sh
./gradlew spotlessApply
./gradlew build
```

Run checks relevant to your changes and record the results in the PR.

## Commits

Use the [commit template](../.gitmessage.txt) and Conventional Commits. Write the type and optional scope in English and the description in Korean. Example: `feat(team): 팀방 초대 기능 추가`.

Keep the subject short. Use the optional body for what changed and why, and the footer for issue references.

With Node.js 24, install the hook and enable the template once per clone.

```sh
npm install
git config --local commit.template .gitmessage.txt
```

## Pull requests

`develop`과 `main`에는 PR을 통해 병합합니다. PR 제목은 커밋과 같은 형식을 사용합니다. CLI나 에이전트로 작성할 때도 [PR 템플릿](../.github/pull_request_template.md)을 따릅니다.

Fill in the overview, changes, verification results, and `Merge Danger`. Set `Door` to `two-way` for easy rollbacks or `one-way` for hard-to-reverse changes. Summarize the affected area under `Blast Radius`. Call out API and database migration changes. Use `Closes #123` to close a linked issue on merge.

두 브랜치 모두 병합 전에 `build`와 `conventions`가 통과해야 합니다. GitHub Actions는 두 브랜치 대상 PR에 두 검사를 실행하고, 각 브랜치가 업데이트되면 Gradle 빌드를 다시 실행합니다.

### 리뷰 요청

대상 브랜치에 [CODEOWNERS](../.github/CODEOWNERS)가 있으면 GitHub가 백엔드 팀원에게 새 PR 리뷰를 요청합니다. 초안 PR은 리뷰 준비 완료로 전환할 때 요청합니다. 팀원이 바뀌면 README의 백엔드 팀원 목록과 CODEOWNERS를 함께 갱신합니다.

새 이슈와 같은 저장소에서 `main` 또는 `develop`으로 여는 PR에 담당자가 비어 있으면 작성자를 담당자로 지정합니다. 이슈 자동 배정 워크플로는 기본 브랜치에 반영된 뒤 실행됩니다.

### 저장소 설정

- `main`에서 `develop`을 생성하고 두 브랜치 대상 PR에서 `build`와 `conventions`가 실행되도록 GitHub Actions를 설정합니다.
- 두 브랜치에 직접 푸시를 제한하고 PR과 두 CI 체크를 필수로 설정합니다.
- 스테이징 배포는 `develop`에, 운영 배포는 `main`에 연결합니다.
