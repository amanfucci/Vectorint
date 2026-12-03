# Interfaces and compatibility

## Repository and platform boundaries

- `amanfucci/Vectorint` is a fork of [Kamui2040/Vectorint](https://github.com/Kamui2040/Vectorint).
  Upstream is the historical source. There is one Android `:app` module and no
  runtime API dependency on upstream. F-Droid metadata is a separate distribution
  integration with independent signing. [F-Droid notes](FDROID.md)
- Use the checked-in wrapper and version catalog. The inspected branches specify
  JDK/JVM 21, API 23 minimum, compile/target SDK 37, and Build-Tools 37.0.0.
  Application ID `io.github.kamui2040.vectorint` has the `.debug` suffix for
  debug builds. No network service is required for core use.
  [Build notes](BUILDING.md) · [Dependencies](DEPENDENCIES.md) · [Privacy](PRIVACY.md)

## Code ownership and inputs

All package paths below are under
`app/src/main/kotlin/io/github/kamui2040/vectorint/`.

| Boundary | Contract and navigation for maintainers |
| --- | --- |
| Android composition | `VectorintApplication.kt` wires app-scoped storage and services. `MainActivity.kt` coordinates Compose navigation and screen state. Home, History, and Overview are the bottom destinations. |
| Domain | `core/` accepts validated accounts, activity, recurrence, settings inputs, and explicit calendar month. Money uses integer minor units with currency, and booking and account-baseline timestamps preserve seconds and nanoseconds. UI locale formatting stays outside the domain. |
| Persistence | `data/BudgetRepository.kt` and `data/local/RoomBudgetRepository.kt` expose suspending operations over internal DAOs. Confirmation and edits update an existing event atomically. `data/local/VectorintDatabase.kt` and `app/schemas/` define Room migrations. `SettingsRepository.kt` exposes immutable DataStore settings via Flow. Portable and device-local preferences have separate storage responsibilities. |
| History filters | On the feature branches, see `presentation/activity/HistoryFilters.kt`. Expenses Only supports inclusive date-window overlap, top-level category, account, and all-selected-tags matching. A null category means all categories and an empty category key selects Other. Direction is selectable in Budgeting. History preserves filter selection across editing. |
| Overview and trends | On Expenses Only, `presentation/overview/OverviewState.kt` loads a month and account/tag filters. Categories use their top-level root for aggregation. Spending trends take a selected year and account/tag/category filters and display monthly totals. Both use expense data and keep chart geometry out of accounting. |
| Monthly PDF | On Expenses Only, `MonthlyExpenseReport.kt` maps the selected Overview and filters to report data. `MonthlyExpensePdf.kt` paginates it and `OverviewPdfExport.kt` writes to the user-selected Android document URI as `application/pdf`, with suggested name `Vectorint-YYYY-MM-expenses.pdf`. It includes every filtered activity in each group and omits charts. It has no import contract. |

## Storage and artifacts

- `backup/VectorintBackup.kt`, `VectorintBackupCodec.kt`, and
  `VectorintBackupValidator.kt` define UTF-8 `application/json` backup data
  with format marker `io.github.kamui2040.vectorint.backup` and a 5 MiB limit.
  The payload includes version, creation timestamp, calculation settings,
  activities, and recurring items. It includes accounts from v7 and custom
  categories from v5. Older payloads use a current-funds field. Array limits,
  field rules, and migrations are defined by the codec and validator.
- At the handoff baseline, `main` and `feature/issue-29` use Room v6 and
  read JSON v1–v7. `feature/expenses-only` uses Room v7 and reads JSON v1–v8.
  The Room 6→7 migration adds category parent and deletion metadata. JSON v8
  adds `settings.expensesOnly` and category hierarchy and deletion fields.
  Legacy backups default to Budgeting. A v8 export does not import into a v7
  reader, which rejects unknown versions. Database downgrades are outside the
  migration contract.
- Android's Storage Access Framework handles JSON export, restore, and the
  automatic-backup folder. The persistable folder grant, trigger settings, and
  run status remain device-local. Before editing these interfaces, read the
  [backup and restore integrity rules](AGENTS.md#backup-and-restore-integrity).
- The Expenses Only push workflow uploads `vectorint-debug-installable` with
  `app-debug.apk` after verifying the debug signature. The Issue 29 workflow
  also uploads `vectorint-release-unsigned`. The latter is unsigned output.
  See [STATE.md](STATE.md) for branch-specific run evidence.
