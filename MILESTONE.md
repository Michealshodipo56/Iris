# Iris milestones

Updated 2026-12-07. `[x]` means code integrated locally; CI and device validation are separate evidence fields.

| # | Deliverable and acceptance criterion | Dependencies | Implementation | Test evidence | Commits / PR | Blockers / next step |
|---|---|---|---|---|---|---|
| 1 | Preserve companion-first floating interface, voice input, safe activation and bounded action engine | Android permissions | [x] in main | Existing repository tests and prior CI; revalidate exact new head | main `4aaa857` / PRs #1–#28 | Physical phone check pending |
| 2 | Integrate cross-app observation, request cancellation, document lifecycle and emulator execution tests | 1 | [x] local integration | PR #29 head build success, emulator smoke failure (run 47191764959); combined head build passed; emulator failed awaiting accessibility service | `5a68ad2` incorporates `iris-universal-execution` | PR #31 runs 47925298751 and 47926194978: build passed, emulator failed awaiting accessibility service. Diagnostic: enabled and app-op allowed, but zero bound services. Run 47927261381 showed zero bound services before instrumentation; run 47928396491 showed it bound before instrumentation, then unbound during the test. Run 47929344082 still failed after re-enabling it inside the test; next revision uses shell-only automation during binding. |
| 3 | Integrate grounded offline local navigation | 1 | [x] local integration | PR #30 head build and emulator smoke success (run 47913141253); combined head not run | `e67c489` incorporates `iris-local-navigation` | Run combined CI |
| 4 | General conversation without screen; bounded follow-up memory; clear and disable settings | 2 | [x] local | Unit/integration tests added, not executed; no live model test | `66918cf`, `0997b34`, `09fa06e`, `bd4d3fc` | Run CI and provider acceptance |
| 5 | Risk-based autonomous navigation, explicit review of consequential actions | 2, 4 | [~] safe container scrolling; other actions remain conservative | Existing policy tests; combined head not run | `09fa06e` | Test across apps; design additional narrowly grounded categories |
| 6 | Multiple providers, model discovery, secure key options, managed backend | 4 | [~] optional standard `/models` discovery added locally; single session provider exists | Unit and emulator tests added, not run; synthetic probe on earlier head only | `98737a6` | No deployed managed endpoint or credentials |
| 7 | Reliable complex multi-app tasks with failure recovery and outcome evidence | 4, 5, 6 | [~] bounded one-action loop exists | Deterministic/emulator tests, live model scenarios outstanding | — | Need real compatible provider and trials |
| 8 | Authorized file lifecycle and document workflows | 7 | [~] SAF text editor and reviewed save copy | Existing branch lifecycle tests; combined head not run | included in `5a68ad2` | General file workflow outstanding |
| 9 | Concurrent monitoring, permitted schedules and attention bell | 1, 7 | [~] bounded monitor and bell exist | Existing tests; device acceptance pending | main | OEM lifecycle/battery validation |
| 10 | Stable signing, emulator and physical acceptance, distribution | 1–9 | [~] signing workflow exists | Existing emulator CI on earlier heads; physical tests not performed | main | Owner signing key and device access required |

## Current validation and publishing state

PR #31 is published at https://github.com/Michealshodipo56/Iris/pull/31 on branch `iris-intelligence-memory`. The GitHub connection has admin/push access. CI runs 47925298751, 47926194978, 47927261381 and 47928396491 all passed the build job but failed the Android emulator job while waiting for the Iris accessibility service. The last run confirmed that the service was bound before instrumentation and unbound during the test. Run 47929344082 still failed after toggling. The new test revision uses shell-only UI automation while binding, then switches to accessibility observation for overlay assertions. Do not merge until the exact new head passes both jobs.

This workspace has no Android SDK, Gradle or attached physical phone. No local Android build or physical acceptance test was performed. A configured live AI provider and platform-managed provider are also unavailable. PR #29's earlier emulator job failed; PR #30 passed on its own branch. Neither independently validates PR #31's combined code.
