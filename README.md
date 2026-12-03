# Vectorint — Expenses Only fork

This branch documents the original Expenses Only preview. It includes the monthly PDF report, activity tag suggestions, and both app modes. For consolidated versions, see the [default branch](https://github.com/amanfucci/Vectorint/tree/main) and the [fork releases](https://github.com/amanfucci/Vectorint/releases).

Vectorint is a local-first Android app for tracking expenses and managing a
budget. This is the **divergent `amanfucci/Vectorint` fork** of K2040’s Vectorint.
The `feature/expenses-only` branch adds a workflow for tracking expenses without
maintaining an account balance. [Upstream project][upstream] · [Shared
baseline][baseline] · [Fork changes][diff]

## Two ways to use Vectorint

| Mode | Home and widgets | Account setup |
| --- | --- | --- |
| **Expenses only** | See expense totals for the selected month, including planned expenses. The widgets show the current month’s expense total. | Enter a name and currency. Accounts identify payment sources such as Everyday or Cash. |
| **Budgeting** | See **Available now** alongside planned spending and, if enabled, expected income. | Enter current funds and choose which accounts contribute to **Available now**. |

Switch modes in **Settings → Calculation → Expenses only**. Existing balances
and income stay in your data so you can switch back to Budgeting. Use the same
currency for accounts you want to track together.

## What changed in this fork

| Area | Changes |
| --- | --- |
| **Activities** | In **Add activity**, **Accounted on** starts with today’s date and lets you pick an earlier day. **Plan for next month** sets the date to the first of next month. Choose **Monthly recurrence** for a repeating activity. The transaction date is also editable from the activity editor. |
| **Categories** | Manage built-in and custom categories together. Add and edit subcategories. Deleting a category moves its assigned activities to **Other** and preserves the activity records. |
| **Tags** | Reuse an existing tag from the suggestions below the input in **Edit activity**. Type to narrow the list before choosing a tag. |
| **History** | Browse weeks and months in a scrollable date picker. Filter cards by account, top-level category, and tags using scrollable choices. The direction filter is available in Budgeting mode. Your selections carry through when you open an activity, edit it, and return. |
| **Overview** | Filter monthly expenses by account and tags. Tap a pie slice or legend entry to see its amount, share, and underlying activity cards. Open a card from Overview to edit it. |
| **Spending trends** | Open a monthly time series from Overview. Filter the line chart by account, tags, or top-level category. |
| **Monthly PDF** | Save the selected month and its active filters as a chart-free, paginated report. It includes the total, category amounts and shares, and every matching activity with its date, status, account, category, and tags. |
| **Backups** | Choose an automatic-backup folder to enable daily backups on first setup. The current JSON format also stores category edits and the mode setting. The importer supports earlier backup formats. |
| **Interface** | Updated Material 3 shapes and navigation, shared activity cards across History and Overview, and localized fork controls in English, German, Portuguese, Spanish, Italian, and French. |

[Project changelog][changelog]

## Screenshots

These screenshots come from an Android UI test running the fork with synthetic
expenses.

| Expenses Only Home | History filters |
| --- | --- |
| <img src="docs/screenshots/expenses-home.png" width="260" alt="December Home with a total of $1,031.80 and the quick add activity button"> | <img src="docs/screenshots/history-filters.png" width="260" alt="Expanded History filters for date, top-level category, account, and tags above the activity cards"> |

| Existing tags in the activity editor | Monthly Overview and PDF export |
| --- | --- |
| <img src="docs/screenshots/edit-activity-tags.png" width="260" alt="Edit activity with a transaction date and reusable tag buttons below the new tag field"> | <img src="docs/screenshots/monthly-overview.png" width="260" alt="Monthly Overview with the Save monthly PDF button and the expenses by category pie chart"> |

| Expanded category activity cards | Spending trends |
| --- | --- |
| <img src="docs/screenshots/overview-expanded.png" width="260" alt="Housing selected in the pie chart with its amount, share, and an expanded rent activity card"> | <img src="docs/screenshots/spending-trends.png" width="260" alt="Monthly expense line chart with a year selector, filters, and December’s total"> |

## Save a monthly expense report

1. Open **Overview** and select a month.
2. Open **Filters** to choose an account, tags, or both. Tag selection matches
   activities that have every selected tag.
3. Tap **Save monthly PDF** and choose a destination in Android’s file picker.

The report includes the activity details for every category, regardless of which
category was expanded on screen. For an editable backup, use the JSON export
under **Settings → Data & Backup**.

## Back up or move your data

- Open **Settings → Data & Backup → Automatic backup** and choose a folder.
  On first setup, **Timed backup** defaults to **Daily**. You can also choose
  weekly backups or enable backups after saved changes, at app start, or when
  Vectorint moves to the background.
- Use **Export backup** for a manual JSON copy or **Restore backup** to import
  an existing file. Restore replaces the app’s current records and settings.
  Vectorint validates the file before importing it.
- Vectorint works offline without signing in. The app stores financial data on
  your device and writes backups through the Android folder you choose.
  [Privacy policy][privacy]

## AI use and artwork

OpenAI Codex assisted development of this fork, including implementation,
regression tests, validation, and documentation. Vectorint runs its budgeting,
charts, and PDF generation on the Android device.

K2040 directed the creation of the upstream **Vectorint Raven** artwork using
OpenAI and contributed that artwork under CC BY 4.0. The fork uses the upstream
Raven artwork and K2040 creator logo. See the licence details below.

## Get the fork or build it locally

The fork supports **Android 6.0 and newer**. For a test build, open a successful
run of **Build debug APK** for `feature/expenses-only` and download
`vectorint-debug-installable` from **Artifacts**. Extract `app-debug.apk` from the
ZIP. The debug build uses the `.debug` application ID, so Android stores its data
separately from the production app. [Fork debug builds][actions] ·
[Upstream F-Droid listing][fdroid]

To build and validate locally, install JDK 21, Android SDK Platform 37, and
Android SDK Build-Tools 37.0.0. Point `JAVA_HOME` at JDK 21 and use Gradle to
build and check the app.

```shell
./gradlew ktlintCheck testDebugUnitTest assembleDebug lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
[Build notes][building] · [Dependency inventory][dependencies]

## Licence and credits

Copyright 2026 K2040 for the upstream project. Vectorint source is licensed under
GPL-3.0-only. Third-party dependencies retain their own licences. [Source
licence][license] · [Third-party notices][notices]

The Vectorint Raven artwork is copyright 2026 K2040 and licensed separately under
CC BY 4.0. Android uses that artwork as the basis for the app icon and in-app
Raven. The K2040 creator logo shown in the About card was supplied and contributed
by K2040. [Raven artwork][raven] · [CC BY 4.0 terms][art-license] ·
[Creator logo][logo]

[upstream]: https://github.com/Kamui2040/Vectorint
[baseline]: https://github.com/Kamui2040/Vectorint/commit/717c458aea8471cec2e0f45ad64667dd33c03ac6
[diff]: https://github.com/amanfucci/Vectorint/compare/main...feature/expenses-only
[changelog]: CHANGELOG.md
[privacy]: PRIVACY.md
[actions]: https://github.com/amanfucci/Vectorint/actions/workflows/build-debug-apk.yml?query=branch%3Afeature%2Fexpenses-only
[fdroid]: https://f-droid.org/packages/io.github.kamui2040.vectorint/
[building]: BUILDING.md
[dependencies]: DEPENDENCIES.md
[license]: LICENSE
[notices]: THIRD_PARTY_NOTICES.md
[raven]: app/src/main/res/drawable-nodpi/vectorint_raven.png
[art-license]: LICENSES/CC-BY-4.0.txt
[logo]: app/src/main/res/drawable-nodpi/k2040_logo.png
