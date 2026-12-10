# Iris milestones

Updated 2026-12-10. `[x]` means implemented in main; `[~]` means partial. CI evidence is separate from real provider and physical-device acceptance.

| # | Deliverable and acceptance criterion | Dependencies | Implementation | Test evidence | Commits / PR | Remaining work |
|---|---|---|---|---|---|---|
| 1 | Companion-first robot, voice input, bounded action engine and activation | Android accessibility permission | [x] | Earlier automated coverage plus run 47933034153 | PRs #1–#28 | Physical drag, voice and lock checks on user's phone |
| 2 | Cross-app observation, cancellation and document lifecycle | 1 | [x] foundation merged | Build, unit/lint and Android 13 instrumentation in run 47933034153; one cross-app method skipped | PR #31, merge `50a5c91` | Run full real accessibility interaction in a runner that preserves the service |
| 3 | Grounded offline app and screen navigation | 1 | [x] merged | PR #30 head passed; combined build/instrumentation run 47933034153 passed | PR #31 | Validate installed apps on physical phone |
| 4 | General written conversation without a screen; bounded follow-up memory; clear/disable | 2 | [x] code merged | Unit and screenless engine integration tests passed in build run 47933034153 | PR #31 | Live compatible model conversation and follow-up acceptance |
| 5 | Risk-based autonomy and consequential-action approval | 2, 4 | [~] grounded list scrolling and editable-field focusing run automatically; other actions reviewed | Policy tests in run 47933034153 and focus tests plus Android emulator in run 47935371624 passed | PRs #31–#32, merge `2a2b533` | Validate automatic focus across apps; expand other narrowly safe categories |
| 6 | Multiple providers, model discovery, secure credentials and managed backend | 4 | [~] provider picker, per-provider model, opt-in encrypted key, custom endpoint, legacy settings migration and `/models` discovery merged | Build, unit, lint, APK and Android 13 emulator passed in runs 47943802552 and 47944744550; no live provider test | PRs #33–#34, merges `70f945d` and `22f61dc` | Live model acceptance and managed backend |
| 7 | Reliable complex multi-app tasks, recovery and outcome evidence | 4–6 | [~] bounded observe/act/verify engine | Deterministic tests passed; no live multi-app model acceptance | PR #31 | Real provider trials and failed-action recovery matrix |
| 8 | Authorized file workflow and AI document tasks | 7 | [~] SAF text preview, edited copy and rotation lifecycle | Document emulator tests passed in run 47933034153 | PR #31 | Discovery, rename/move/share and end-to-end document/email flow |
| 9 | Concurrent monitoring, permitted schedules and attention bell | 1, 7 | [~] bounded watches and bell | Existing unit tests passed | main | Concurrent/persistent watches, OEM battery acceptance |
| 10 | Stable signing, release and physical-device acceptance | 1–9 | [~] signing workflow exists | CI produced development-only APK; physical testing not performed | main | Owner signing key, update continuity and itel Android 13 trials |
| 11 | Offline natural navigation and voice handoff | 1, 3 | [~] simple phrasing, foreground close and direct voice launch merged | Build, unit, lint and Android 13 emulator passed in run 48021152211; no physical phone test | PR #35, merge `0e4b9f9` | Verify speech provider behavior on itel phone and model-backed compound tasks |
| 12 | Configurable hands-free wake phrase | 1, 11 | [~] opt-in foreground microphone service, notification, trainable phrase model and settings merged | Build, lint, unit and Android 13 emulator passed in run 48025839709; no live wake detection | PR #36, merge `bdb8f44` | Picovoice key, real phone permission/wake, false-positive and battery acceptance |
| 13 | Wake-to-command offline handoff | 3, 11–12 | [~] auto-dispatch safe local voice requests, spoken turn-off, configurable prefix merged | Build, unit, lint and Android 13 emulator passed in run 48091305105; no live voice test | PR #37, merge `04abe90` | Live recognition timing and wake-to-action acceptance on phone |

| 14 | One-key AI setup and keyless wake investigation | 6, 12 | [~] provider inference for distinctive key signatures, fallback provider choice, model list, synthetic model check and encrypted save implemented locally | Provider identification unit test added; CI pending | Pending PR | Opaque keys still need a one-tap provider choice; keyless Hey Iris detector needs a distributable model and device validation |

## Evidence and limitations

PR #31 merged into main as `50a5c9121e59af5898252ea6cecf2e0cf694d30c` after its exact head `d2cecdaa9942903b8e89d09c45c056cf9f64f466` passed both jobs in [Android CI run 47933034153](https://github.com/Michealshodipo56/Iris/actions/runs/47933034153). CI verified that Iris's accessibility service bound on Android 13 before instrumentation. The instrumentation suite completed with zero failures and **one explicit skip**: the real cross-app method cannot keep the service bound under this instrumentation harness. Do not treat that skipped case, the settings screenshots, or a synthetic provider probe as real autonomous task acceptance.

No live AI provider, platform-managed backend, owner signing key or physical device was available in this session. The work remains short of MVP completion. Earlier PR #29 emulator failure led to the documented harness investigation; PR #30 passed separately and its code was integrated in PR #31.

