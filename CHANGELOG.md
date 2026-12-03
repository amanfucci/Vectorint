# Changelog

All notable user-facing changes will be recorded here.

## 0.1.0 — Fork preview

- Switch between Expenses Only and Budgeting while retaining balances and income.
- Add editable transaction dates, planning for next month, and monthly
  recurrence. Manage the built-in and custom category hierarchy together.
- Combine History filters for date, top-level category, account, and tags. Use
  the direction filter in Budgeting. Returning from an edit preserves filters.
- Expand Overview expense categories, edit matching activities, and explore
  monthly spending trends. Export the filtered overview as a paginated PDF.
- Reuse existing tags directly from the activity editor.
- Default to daily backups when a folder is first chosen. Use JSON backup v8
  for the mode and category hierarchy. Keep import support for older backups.

## 0.0.12 — Prior source baseline

- Tighten About into a smaller, easier-to-scan card with a current-version
  changelog, clear licence details, and labelled links for the repository, app
  website, main website, and Ko-fi support.
- Add a dedicated in-app Privacy page that reflects the public privacy policy for
  local data use, backups, notifications, data removal, and privacy questions.
- Clarify the public privacy policy around locally processed financial and
  user-authored data, Android document providers, system-calendar access, and
  lock-screen reminder privacy.
- Add an accessible sign control to Current funds so a negative balance can be
  entered even when the device keyboard does not provide a minus key.

## 0.0.11 - Tagged 2026-09-16

- Add separate local accounts with their own Current funds baseline and an
  explicit choice to include each account in Available now. A single account is
  selected automatically; multiple accounts use direct selection chips in entry
  editors.
- Add local automatic JSON backups to a user-selected folder, with optional
  after-change, app-start, app-background, daily, and weekly triggers, verified
  writes, and ten-file retention.
- Add detailed and compact home-screen widgets for the current month's Available
  now amount, including safe setup, unavailable, and retry states. Tapping the
  compact widget opens one-off entry creation.
- Make Home easier to scan with collapsible current-month details and a clearer
  add-entry action, and move optional automatic-backup guidance behind an
  accessible information control.

## 0.0.8 - 2026-09-10

- Publish Vectorint's first production release with the complete initial feature
  set.
- Add reusable English and German store descriptions, screenshots, and privacy
  information.
