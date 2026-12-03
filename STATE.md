# State on main

**Established from source.** This is the default branch of the fork. The
handoff covers source at `717c458aea8471cec2e0f45ad64667dd33c03ac6`, which
matches the shared upstream commit. It contains the Available now budgeting
workflow, accounts, activities and recurrence with reminders, local JSON and
automatic backups, and the six-language localization baseline. The app declares
version 0.0.12 (code 13). Room is v6 and backups are v7. This baseline predates
the Issue 29 and Expenses Only features and does not contain their workflows.
[Source tree](https://github.com/amanfucci/Vectorint/tree/717c458)

**Verification.** GitHub branch metadata, source history, schema files, and backup
constants were inspected. No fresh APK build or device run was performed on
this branch for the handoff. The source version number does not establish a
published release of this fork.

**Open work.** Maintain the upstream-derived baseline unless the maintainer
chooses a merge or release direction. Feature QA applies on its implementation
branches. [Open questions](TASKS.md)

## Branch map

These are the inspected source commits immediately before the documentation
handoff on 2026-12-03. Subsequent documentation commits advance the refs.
Run `git rev-parse HEAD` for the current commit.

| Branch in the fork | Source baseline | Role |
| --- | --- | --- |
| `main` | [`717c458`](https://github.com/amanfucci/Vectorint/commit/717c458aea8471cec2e0f45ad64667dd33c03ac6) | Default branch and shared upstream source baseline. |
| `feature/issue-29` | [`34252a7`](https://github.com/amanfucci/Vectorint/commit/34252a76f7ade254ec7d5390e3935728703583e2) | First category hierarchy, History filters, and APK workflow. |
| `feature/expenses-only` | [`d4468d1`](https://github.com/amanfucci/Vectorint/commit/d4468d193ae2e2664cf3f350f42e73bf8a19e1a7) | Broader fork features, PDF export, existing tag suggestions, and README screenshots. |

Source ancestry at handoff runs from the shared baseline through Issue 29 to
Expenses Only. These handoff changes are documentation on each branch.
[Compare the source baselines](https://github.com/amanfucci/Vectorint/compare/717c458...d4468d1)
