# Tasks and open questions

This is a handoff backlog. Priorities are suggested, and each item applies only
where its code exists. [STATE.md](STATE.md) records completed work and evidence.

| Priority | Status and scope | Acceptance criteria |
| --- | --- | --- |
| P1 | Verification pending on Android device, Expenses Only. Exercise PDF save via Android's document picker. Host tests establish report data and pagination, while end-to-end file writing and viewing remain unverified here. | With synthetic data, choose a month, account, and tags. Open the saved file in a PDF viewer and compare totals, category shares, planned/confirmed dates, and all cards to Overview. Check multiple pages, an empty month, picker cancellation, and a failed provider write. |
| P1 | Verification pending on Android device, Expenses Only. Exercise scheduled backups and transfer from an older app install. | Save a genuine v7 backup with synthetic accounts, recurring items, categories, and tags, then restore it on the newer build. Confirm values and assignments, round-trip v8, check folder selection and verified readback, and observe a timed job under normal Android scheduling. Verify that unrelated files survive retention. |
| P2 | Verification pending on Android device, relevant feature branches. Check new Compose workflows with TalkBack, large text, and rotation. | Verify card editing preserves filters, category and tag selectors remain reachable, pie results are accessible via text, dates remain editable, and longer localized strings stay readable. |
| P2 | Confirmed documentation discrepancy, Expenses Only. Its unreleased changelog still describes the earlier History selector and omits the broader Expenses Only changes. | Reconcile the current branch's entries with its README and source while keeping historical release entries. Describe the top-level category picker, mode-dependent direction filter, dates, backups, and reports accurately. |
| Deferred | Maintainer decision. Future merge direction and production publication have no recorded approval. | Record the intended target branch, whether to retain the Issue 29 branch, and the release channel. If publication is requested, complete the device, accessibility, reproducibility, signing, and approval gates in [AGENTS.md](AGENTS.md) and [BUILDING.md](BUILDING.md). |

No reproducible runtime defect is established in this handoff. The device checks
above are unverified scenarios. A regression report should identify the branch
and commit, device or host API, synthetic input, expected behavior, and observed
output, then add a focused regression check when warranted.
