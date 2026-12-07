# Iris milestones

Updated 2026-12-07. `[x]` means code integrated locally; CI and device validation are separate evidence fields.

| # | Deliverable and acceptance criterion | Dependencies | Implementation | Test evidence | Commits / PR | Blockers / next step |
|---|---|---|---|---|---|---|
| 1 | Preserve companion-first floating interface, voice input, safe activation and bounded action engine | Android permissions | [x] in main | Existing repository tests and prior CI; revalidate exact new head | main `4aaa857` / PRs #1–#28 | Physical phone check pending |
| 2 | Integrate cross-app observation, request cancellation, document lifecycle and emulator execution tests | 1 | [x] local integration | PR #29 head build success, emulator smoke failure (run 47191764959); new combined head not run | `5a68ad2` incorporates `iris-universal-execution` | Failed job timed out awaiting accessibility service; reset stale service setting and extend startup deadline; validate combined CI before merge |
| 3 | Integrate grounded offline local navigation | 1 | [x] local integration | PR #30 head build and emulator smoke success (run 47913141253); combined head not run | `e67c489` incorporates `iris-local-navigation` | Run combined CI |
| 4 | General conversation without screen; bounded follow-up memory; clear and disable settings | 2 | [x] local | Unit/integration tests added, not executed; no live model test | `66918cf`, `0997b34`, `09fa06e`, `bd4d3fc` | Run CI and provider acceptance |
| 5 | Risk-based autonomous navigation, explicit review of consequential actions | 2, 4 | [~] safe container scrolling; other actions remain conservative | Existing policy tests; combined head not run | `09fa06e` | Test across apps; design additional narrowly grounded categories |
| 6 | Multiple providers, model discovery, secure key options, managed backend | 4 | [~] optional standard `/models` discovery added locally; single session provider exists | Unit and emulator tests added, not run; synthetic probe on earlier head only | `98737a6` | No deployed managed endpoint or credentials |
| 7 | Reliable complex multi-app tasks with failure recovery and outcome evidence | 4, 5, 6 | [~] bounded one-action loop exists | Deterministic/emulator tests, live model scenarios outstanding | — | Need real compatible provider and trials |
| 8 | Authorized file lifecycle and document workflows | 7 | [~] SAF text editor and reviewed save copy | Existing branch lifecycle tests; combined head not run | included in `5a68ad2` | General file workflow outstanding |
| 9 | Concurrent monitoring, permitted schedules and attention bell | 1, 7 | [~] bounded monitor and bell exist | Existing tests; device acceptance pending | main | OEM lifecycle/battery validation |
| 10 | Stable signing, emulator and physical acceptance, distribution | 1–9 | [~] signing workflow exists | Existing emulator CI on earlier heads; physical tests not performed | main | Owner signing key and device access required |

## Current validation and publishing state

The combined branch is `iris-intelligence-memory` based on main `4aaa857`. `git diff --check` is clean as of this update. This execution environment has no `gradle`, Android SDK, `adb` or `kotlinc`; build, lint, unit and emulator tests have **not** run here. `git push` returned `fatal: could not read Username for 'https://github.com': terminal prompts disabled`. The GitHub connector returned `Unknown tool` while fetching repository metadata. Public GitHub API confirms five open PRs (#17–#19, #29–#30); older #17–#19 are based on divergent historical code and were not merged. PR #29's Android emulator job failed, while PR #30 passed; neither result validates this combined head. There is no published PR, new CI result or merge for this branch. Resolve authenticated GitHub access, push this exact head, run CI, inspect failures, then merge a successful PR.
