# Memory of the autonomous contour

These two ledgers are what makes the contour a loop instead of a queue. They are committed
deliberately: a lesson that lives only in `.kiln/` dies with the run, and the whole point is that
the next app starts knowing it.

| File | One line per | Fields |
|---|---|---|
| `lessons.jsonl` | defect the checker found and fixed | `id`, `symptom`, `rootCause`, `fixClass`, `prevention`, `preventionLivesIn`, `evidence`, `slot`, `round`, `runId`, `recordedAt` |
| `decisions.jsonl` | round the orchestrator ran | `runId`, `slot`, `round`, `recordedAt`, `gate`, `outcome`, `roles`, `lessons` |

Rules:

- Both files are **append-only**. A wrong lesson is corrected by a later, better one, never by
  rewriting history.
- A lesson missing any of its first five fields is rejected by `validateLessons()` and is not
  stored; an unreadable line is skipped rather than crashing the reader.
- `preventionLivesIn` names where the prevention actually is: an existing check (with the finding
  that it caught this class), a check added in the same round, or a rule/skill file. "Be more
  careful" is not a prevention and has no home.
- Pruning is a deliberate edit with a reason, never automatic.
