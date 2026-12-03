# Decisions

The entries below describe committed behavior or standing maintenance policy.
The commit links identify evidence. Rationale describes the practical constraint
the decision addresses. See [STATE.md](STATE.md) for local applicability.

| Decision | Rationale and alternatives | Evidence |
| --- | --- | --- |
| Keep the upstream baseline and fork feature branches distinct. | The fork introduces an expense-tracking workflow while the baseline retains budgeting centered on Available now. A merge to the default branch and production release remain separate decisions. | [Shared baseline](https://github.com/Kamui2040/Vectorint/commit/717c458aea8471cec2e0f45ad64667dd33c03ac6), [fork README revision](https://github.com/amanfucci/Vectorint/commit/d4468d1) |
| Use an optional Expenses Only setting and historical data retention. | Users can track expenses without entering funds. Preserving stored balances and income lets them return to Budgeting. Booking date, budget month, and recurring occurrence identity remain distinct. | [Expenses Only implementation](https://github.com/amanfucci/Vectorint/commit/db6542e) |
| Group categories by their top-level ancestor and maintain one activity card model. | One expense contributes to one slice. Built-in category edits and deletions can be represented as overrides, with affected records moved to Other rather than deleted. History and Overview can edit the same activity identity. | [Initial hierarchy and card work](https://github.com/amanfucci/Vectorint/commit/ef8bf97), [editable hierarchy](https://github.com/amanfucci/Vectorint/commit/db6542e) |
| Export the same monthly expense view through Android's document picker. | A printable PDF can show totals, shares, and every matching card independent of on-screen expansion. A chart or screenshot would omit the requested tabular details. The editable transfer format remains JSON. | [Tag suggestions and PDF implementation and tests](https://github.com/amanfucci/Vectorint/commit/e3e1893) |
| Version backup JSON independently of Room and keep legacy readers. | Portable data exchange and on-device migration have different lifecycles. Strict validation and atomic replacement protect financial data. Automatic backup writes to a user-selected folder and schedules daily by default on first folder selection on the Expenses Only branch. Android scheduling is inexact. | [Versioned codec, migration, and backup settings](https://github.com/amanfucci/Vectorint/commit/db6542e), [repository integrity rules](AGENTS.md#backup-and-restore-integrity) |
| Build an installable debug APK on feature-branch pushes. | A signature-verified debug artifact supports testing. The production identifier, release signing, and F-Droid publication retain separate release gates. | [Issue 29 APK workflow](https://github.com/amanfucci/Vectorint/commit/34252a7), [Expenses Only workflow](https://github.com/amanfucci/Vectorint/commit/d29555a), [release policy](BUILDING.md) |
| Disclose AI-assisted work and preserve artwork attribution. | OpenAI Codex assisted fork development, regression tests, validation, and documentation. Upstream Raven artwork was created with OpenAI under K2040's direction and is CC BY 4.0. README screenshots depict the running app with synthetic data. | [README and screenshot commit](https://github.com/amanfucci/Vectorint/commit/d4468d1), [third-party notices](THIRD_PARTY_NOTICES.md) |

## Limits and open decisions

- The recorded product boundary keeps bank sync and foreign-exchange aggregation
  outside the core and requires separate maintainer approval for publication.
  [Repository instructions](AGENTS.md)
- Physical-device results for document providers, timed backups, and assistive
  technology are not recorded in this handoff. [Verification tasks](TASKS.md)
- The branch history establishes where the features landed. It does not establish
  a decision to merge, retire a feature branch, or ship a production build.
