# Fixed Bugs

## Bug List

| Bug ID | Severity | Area | Environment | Fixed | Fix | Summary |
| ------ | -------- | ---- | ----------- | ----- | --- | ------- |
| [BUG-002](bugs/BUG-002.md) | S2 | billing-period | local | 2026-12-26 | PR #5 (ab963d8) | A new billing period copies the previous period's current reading on the 1st, usually still 0, and never updates it, so the next month's consumption is computed from 0. |

## Details

<!-- Per-bug details live in bugs/BUG-NNN.md (stable path). `bugs-archive` moves only the table row between bugs-open.md and bugs-fixed.md and appends the Resolution line to that file. -->

Details for every bug live in `bugs/BUG-NNN.md`, linked from its row.
