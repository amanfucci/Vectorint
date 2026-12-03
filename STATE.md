# State of the 0.1.0 consolidation

**Established from source and history.** The release candidate combines both
feature branches and the previous default branch. The candidate version is
0.1.0 (Android version code 14). The prior Expenses Only handoff baseline is
`d4468d193ae2e2664cf3f350f42e73bf8a19e1a7`, at
version 0.0.12 (code 13).

| Source commit | Completed work |
| --- | --- |
| [`db6542e`](https://github.com/amanfucci/Vectorint/commit/db6542e) | Added Expenses Only, monthly Home and widget expenses, dated and next-month activity creation, date editing and monthly recurrence, category and subcategory edits, History filters and retained edit state, Overview filters and interactive category cards, spending trends, first-setup daily backups, Room v7 and backup v8, and Compose updates. |
| [`d29555a`](https://github.com/amanfucci/Vectorint/commit/d29555a) | Added installable, signature-verified debug APK builds on pushes to this branch. |
| [`e3e1893`](https://github.com/amanfucci/Vectorint/commit/e3e1893) | Added existing tag suggestions to Edit activity and a chart-free monthly PDF using the selected Overview filters with all matching activity details. |
| [`d4468d1`](https://github.com/amanfucci/Vectorint/commit/d4468d1) | Documented fork divergence, AI assistance, feature use, and six screenshots captured from the app using synthetic expenses. |

**Verified results.** Historical JDK 21 validation for the report changes
passed `ktlintCheck`, `testDebugUnitTest`, `assembleDebug`, and `lintDebug`.
The tracked tests include report contents, empty-month handling, pagination,
migration, and legacy backup decoding. The screenshot capture ran the app in a
host-side Android UI test with synthetic data. GitHub Markdown rendered all six
images, and the six image blobs were checked against the remote. The prior
README commit passed the debug APK workflow and contained the named debug
artifact at handoff.
[Report tests](https://github.com/amanfucci/Vectorint/blob/e3e1893/app/src/test/kotlin/io/github/kamui2040/vectorint/presentation/overview/MonthlyExpenseReportTest.kt) ·
[GitHub Actions run](https://github.com/amanfucci/Vectorint/actions/runs/47068528366)

**Incomplete verification and known discrepancy.** Physical-device PDF writing
and viewing, long-running Android backup scheduling, and assistive-technology
checks have no result recorded here. The unreleased changelog still describes
the earlier History category and direction controls. No runtime defect was
reproduced during this documentation handoff. [Verification tasks](TASKS.md)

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
