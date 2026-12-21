# Contributing

Start from the latest `main`. Use a branch such as `feat/12-team-invite` or `fix/login-error`. Use a GitHub issue to track shared work when applicable.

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

Push changes to a working branch and open a PR against `main`. Merge changes into `main` through a PR. Use the same title format as commits and follow the [PR template](../.github/pull_request_template.md), including when using the CLI or an agent.

Fill in the overview, changes, verification results, and `Merge Danger`. Set `Door` to `two-way` for easy rollbacks or `one-way` for hard-to-reverse changes. Summarize the affected area under `Blast Radius`. Call out API and database migration changes. Use `Closes #123` to close a linked issue on merge.

GitHub Actions runs the Gradle build and contribution checks when a PR targeting `main` is opened, reopened, or updated with new commits. Editing the PR title or body reruns the contribution checks, which validate commit messages, the PR title, and required sections in the PR body.

Before merging, confirm that `build` and `conventions` pass. The Gradle build runs again when the merge updates `main`.
