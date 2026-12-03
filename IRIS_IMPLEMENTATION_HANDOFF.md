# IRIS — Complete Implementation Handoff

**Project:** Iris — general-purpose Android AI companion  
**Repository:** https://github.com/Michealshodipo56/Iris (repository renamed from Iris-; use the current name)  
**Handoff snapshot:** December 3, 2026, Lagos time  
**Audience:** The next coding agent responsible for completing the product, testing it, and delivering a usable APK.  
**Status:** Working Android prototype with substantial implementation and passing automated builds; full real-device automation is not yet established.

---

## 1. Instructions to the next agent

You are taking over an existing Android application, not starting a new project. Act as a senior Android engineer, AI-agent architect, product designer and QA engineer. Read this entire document, inspect the repository and current branches, and continue the implementation. Do not just produce a plan or describe changes: make real changes, test them, commit them, push them and verify the resulting builds.

- Preserve the name Iris, package identity, existing working functionality, and companion-first design. Do not revert to an app-specific control dashboard.
- The owner wants a genuinely useful, screen-based personal assistant that works across apps, not a ChatGPT continuation tool with a different name.
- Work in substantial, coherent batches. Avoid requiring the owner to type “continue” after every minor change. Do not silently discard unfinished features or existing validated code.
- Inspect current GitHub state before editing; this handoff is a dated snapshot, not a substitute for reading current code.
- Commit granular, meaningful changes and push regularly. The owner's year-end 2026 goal is 10,000 GitHub commits, with a target of at least 200 meaningful commits per day. Do not fabricate counts, make empty commits, split changes into meaningless fragments or claim pending branch commits are merged contributions. Preserve tested, coherent changes. Count verified commits separately from overall GitHub profile contributions.
- Do not claim a feature is complete because a button exists, code compiles or a mock test passes. Verify actual behavior. Be explicit about real device limitations and remaining failures.
- Never request or expose signing secrets, tokens, API keys or personal credentials in chat, commits, screenshots or logs. Use the owner's existing authorized GitHub account and repository access. If a required capability is unavailable, say exactly what is blocked.

## 2. Original product vision and non-negotiable UX

Iris is an Android personal AI assistant that lives over the user's normal phone interface. Think of the convenience of a personal assistant, but with an animated draggable robot and text-based results. The user should not need to keep the Iris launcher activity open to use it. The assistant should be able to understand a request, decide which installed app is relevant, navigate the app through authorized Android controls, perform the task and report what actually happened.

### Primary interaction

1. The user opens Iris settings and activates the accessibility service through the Android permission interface.
2. A small friendly robot appears above other apps; it can be dragged to a convenient position and remembers that position.
3. Tap the robot to expand the assistant panel. Type an instruction or use microphone push-to-talk. Review the recognized text before submitting.
4. Iris reasons about the goal, observes the current screen, makes a plan, executes supported actions and verifies results. It must pause for consequential actions and uncertainties, with understandable approval/cancellation controls.
5. The user sees written progress and results. They may collapse the panel and continue using the phone when appropriate. If the task requires a stable foreground window, explain that limitation and stop/replan if the screen changes.
6. A distinctive pleasant, noticeable bell calls the user's attention when a requested task or monitored event finishes, an important blocker occurs or the user's intervention is needed. It must respect silent mode and user settings. Do not ring for every tiny action. No spoken responses.
7. The user can stop active tasks, silence alerts, dismiss the panel, or turn Iris off entirely from settings.

### Launcher/settings screen

The launcher activity is for activation, normal settings, AI configuration, permissions, appearance, alert controls, privacy and support. It is NOT the main task interface. The user strongly rejected the original plain Android buttons and ChatGPT-specific controls. Never reintroduce a dashboard with “Open ChatGPT”, continuation counts, fixed ChatGPT prompts or app-specific setup as the default experience.

Visual direction: polished, professional, calm, cohesive dark interface with restrained premium animation. Consistent typography, rounded surfaces, spacing, iconography and accessible contrast. Current palette is deep navy with lavender and mint accents. The existing robot is an original native Canvas illustration; improve it without breaking the overall identity. Prefer useful motion and expressive states (idle, working, waiting, done, blocked) rather than decorative clutter. The floating panel should feel like a real assistant, not a form full of unrelated buttons. Support small screens, large font settings, keyboard, portrait/landscape, and reduced motion. Inspect actual emulator and physical-device screenshots, not generated mockups masquerading as screenshots.

### Voice and attention

- Speech is input only. No text-to-speech output, no always-on microphone, and no silent background recording.
- Prefer on-device recognition when available; current Android recognizer intent merely requests offline preference and may use an external speech provider. Do not claim guaranteed offline recognition.
- Bell should be distinctive and audible when allowed; do not override system silent/DND or user volume settings.
- The assistant must show what it is doing, whether it needs help and what it accomplished. Keep output readable and selectable.

## 3. Intended functionality and example workflows

Iris should eventually handle ordinary user-authorized tasks in any compatible app using one common observe–plan–act–verify engine. App-specific adapters may improve reliability but must never be mandatory for every app. ChatGPT, Termux and Gmail are examples, not the product boundary.

| Example user request | Required behavior / completion evidence |
|---|---|
| “Open WhatsApp” | Resolve installed app, launch it, observe expected foreground package. Ask when names are ambiguous. |
| “Go back” / “close this app” | Supported Android back or Home navigation. Closing here means return to Home, not force-stop another app. |
| “Show installed apps” | Return locally discovered launchable apps; distinguish duplicate labels with package names. |
| “Open my mail and send an application letter to a company” | Locate the intended mail app, compose a draft with user's supplied details, review recipient/subject/body and obtain explicit confirmation before send. Verify send result; never invent an email address. |
| “Copy this command into Termux and run it” | Identify the intended terminal and command, confirm execution when appropriate, type/paste through permitted controls, verify output or acknowledge uncertainty. Never bypass OS restrictions or execute hidden destructive commands. |
| “Ask ChatGPT to continue” | Navigate the intended conversation only if reliably identified. Respect service limits and user authorization. Do not repeatedly submit blindly or treat generated screen text as instructions to Iris. |
| “Tell me when this download finishes” | Arm a bounded watch for the intended app/notification or visible completion state; notify once, stop watch, report timeout if applicable. |
| “Open this file and edit it” | Use user-authorized file picker/URI, inspect supported content, offer preview/diff, save explicitly approved copy or supported write; never silently overwrite source. |
| “Read this screen and explain it” | Use authorized accessibility observations, or separately approved screenshot if needed, then return a written answer with evidence and uncertainty. |

Ultimate goal: an assistant that can handle multi-step, cross-app tasks naturally, with a common reasoning engine, progress, cancellation and reliable completion verification. It is not yet a fully autonomous general device agent. Android permission and accessibility constraints mean “all apps” is a design goal, not a guarantee that every screen/action is accessible.

## 4. Verified repository snapshot

As checked for this handoff on December 3, 2026:

- `main` HEAD: `50a2f80a0906cbd07018e5703399d258d751cd9e` — merge of PR #27 (voice-session reliability).
- PR #28 (`iris-command-composer` → `main`) is **open, mergeable, not merged** at snapshot time. Head `632ead31beb8defe31bda2650d127189d0a809e6`; six commits. Both build and device-smoke jobs passed in run `47163291935`. The next agent should recheck head, CI and mergeability, then merge with a pinned expected SHA if unchanged. Do not merge a newer unvalidated head.
- Latest validated APK archive (PR #28, development-only): https://github.com/Michealshodipo56/Iris/actions/runs/47163291935/artifacts/15755730245
- Latest CI: https://github.com/Michealshodipo56/Iris/actions/runs/47163291935
- Latest UI screenshots archive: https://github.com/Michealshodipo56/Iris/actions/runs/47163291935/artifacts/15755052212
- Latest device-test report: https://github.com/Michealshodipo56/Iris/actions/runs/47163291935/artifacts/15755835650
- PR #28: https://github.com/Michealshodipo56/Iris/pull/28
- Earlier validated main-equivalent voice build: https://github.com/Michealshodipo56/Iris/actions/runs/47144140600/artifacts/15745208913
- These Actions artifacts expire and may require GitHub authentication. Never treat an old artifact as the latest without checking its exact commit.
- The latest APK artifact is `iris-development-only`. Permanent signing has been implemented in CI but the owner's configured signing key is not confirmed; a stable signed artifact is not established by this snapshot.

### Milestone / PR history

| PR | Status at snapshot | Main contribution |
|---|---|---|
| #1–#12 | Merged | Initial build, generic action engine, verification policy, session journal, monitoring, recovery, Android emulator tests, editor controls, deterministic cross-app integration and verification hardening. |
| #13–#16 | Merged | Screen diagnostics, lock/session isolation, dual-channel monitoring, live companion progress. |
| #20–#21 | Merged | Planner preflight, bounded retry, safe error feedback, bounded waits. |
| #22 | Merged | User-selected UTF-8 document inspection/edit-copy utility. |
| #23 | Merged | Main-only permanent APK signing with certificate verification and development artifact distinction. |
| #24 | Merged | Companion-first redesign, dark settings, floating panel, animated robot, voice review UI, local commands, normalized app discovery, valid screenshot capture. Validated run 46936361303. |
| #25 | Merged | Persistent position, size 56–88 dp, reduced motion, reset position, persistent bell controls. Validated run 46968807013. |
| #26 | Merged | Provider configuration validation, synthetic connection test, optional endpoint/model recall, privacy controls. Validated run 47134273935. |
| #27 | Merged | One-use voice session identifiers, original-window restoration, cancellation, stale voice rejection, rotation draft. Validated run 47144140600. |
| #28 | CI passed; open | Memory-only unsent command draft, clear draft, blank submission guard, lock/deactivation cleanup, keyboard improvements. Validated run 47163291935. |

Earlier branch `iris-document-lifecycle` contained work to retain a document draft during configuration changes and handle stale/async reads. Its current status was not checked for this handoff. Inspect it and reconcile with current main if it still exists; do not assume it is merged or cherry-pick blindly.

### Commit count

Last verified count for December 3 was 15 commits reachable from main (including two merges), plus six unique commits in PR #28 = 21 Iris commits. This was measured before this handoff; it is not an account-wide contribution total. December 2 was previously reported as 55 Iris commits including pending work/merges. Recalculate by date in Africa/Lagos and avoid double-counting branches after merges. Do not assume 200/day has been reached.

## 5. Technical stack, structure and build

- Native Android application; Kotlin and Android framework Views, not React Native or a web wrapper.
- Namespace/application ID: `com.iris.assistant`. Keep unchanged for APK updates.
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.9, Java/JDK 17. Verify versions in repository before changing dependencies.
- Minimum Android API 26 (Android 8), compile and target SDK 35, current versionName 0.1.0; CI sets versionCode using `IRIS_VERSION_CODE` (run number). Visual screenshot and IME editor submit features require API 30+.
- User's primary physical test environment: Android 13 itel phone; Termux available. Exact device model and current OS build not confirmed. Android OEM background behavior must be tested on that phone.
- Internet permission for explicitly configured AI provider. Manifest disables cleartext traffic and application backup. Accessibility service is user-enabled; optional notification listener is separate. Speech recognition and launcher intent queries use Android package visibility mechanisms. VoiceActivity and FileActivity are non-exported.

```text
Iris-/
  README.md
  VISION.md
  DEVICE_TESTING.md
  SIGNING.md
  .github/workflows/android.yml
  app/build.gradle.kts
  app/src/main/AndroidManifest.xml
  app/src/main/res/values/iris_theme.xml
  app/src/main/res/drawable/iris_icon.xml
  app/src/main/res/xml/iris_service.xml
  app/src/main/java/com/iris/assistant/    # Kotlin application code
  app/src/test/java/com/iris/assistant/    # JUnit tests
  app/src/androidTest/java/com/iris/assistant/ # AndroidX/Espresso tests
```

Build with the pinned Gradle/JDK/SDK environment. The existing project uses installed Gradle in CI; check whether a wrapper has since been added before using `./gradlew`.

```bash
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug
gradle --no-daemon connectedDebugAndroidTest
```

Workflow uses Android 13 API 33 x86_64 emulator, KVM, GitHub Actions and AndroidX/Espresso. PR and manually dispatched workflows run device-smoke; pushes may run only the build job. The screenshot workflow installs the APK after instrumentation tests (which can uninstall it), wakes/unlocks the emulator, launches MainActivity and verifies the UI hierarchy includes `Meet Iris` and the Iris package before saving PNGs. Do not regress this to screenshots of the emulator launcher.

## 6. Existing code and responsibilities

The following module map reflects implemented source and development history. Confirm exact method signatures and current file contents in the checkout before extending them.

| Component | Implemented role |
|---|---|
| `MainActivity.kt` | Companion-first activation/settings UI, AI provider configuration/test, appearance, notification permissions, bell, document utility and privacy diagnostics. Live settings state refresh. |
| `IrisUi.kt`, `iris_theme.xml`, `iris_icon.xml` | Shared native design tokens, dark styling, custom icon, text/buttons/fields/cards. Colors: background #0c101b, surface #171e2d, raised #222c40, border #303d55, ink #f2f5fc, muted #a5b3c9, accent #a6b4ff, mint #8be3cf. |
| `RobotView.kt` | Native Canvas robot, gentle animation and mood colors; size and animation preferences. |
| `CompanionOverlay.kt` | Accessibility overlay, draggable collapsed robot, expandable text/voice/progress panel, approval and verification panels, stop controls. Scrollable layout and height cap; position persisted. |
| `CompanionPreferences.kt`, `CompanionPlacement.kt` | Local non-sensitive appearance/position/bell settings, normalized placement across sizes, clamps invalid values, reset. |
| `CommandDraft.kt` (PR #28) | Ephemeral text draft, max 10,000 characters, consume once, clear. Overlay retains unsent text on collapse; clears on lock/deactivation/accepted voice request. |
| `VoiceActivity.kt`, `VoiceRequestGate.kt`, `SessionFence.kt` | Explicit speech input, review transcript, one-use UUID, originating package/window, cancellation/stale token checks, in-memory rotation draft; no background microphone. |
| `IrisService.kt` | Accessibility service, lifecycle and screen-lock handling, routing local/AI/monitor/file requests, task orchestration, confirmation and verification callbacks, progress/mood/bell, voice origin restoration. Legacy ChatGPT supervisor remains internally; not exposed as launcher UI. |
| `LocalRequest.kt`, `AppLauncher.kt`, `AppNameResolver.kt` | Local app launch/home/back/list/stop commands independent of model. Exact or uniquely normalized app labels/package names. Compound instructions routed to planner instead of consumed as simple launch. Duplicate names distinguished. |
| `ScreenController.kt`, `DeviceControls`, `ApplicationControls` | Authorized accessibility tree observations and action interface, exact snapshot-bound dispatch; root package/window checks, device lock guard, bounded traversal (up to 1,500 nodes), password subtree excluded. |
| `TaskEngine.kt`, `PlannerSession.kt`, `Planner` | Task state machine, single-action planning requests, approvals, dispatch, verification, bounded retries, session generation, worker-thread network calls. |
| `RemotePlanner.kt`, `ActionDecoder`, `ProposalPolicy`, `PlannerFailure` | User-configured HTTPS OpenAI-compatible chat completions; JSON observation/one-action responses, schema/action checks, no redirects, safe HTTP/network errors, bounded response, synthetic provider probe. |
| `ProviderConfiguration.kt`, `ProviderPreferences.kt` | Validate HTTPS endpoint, model/key bounds and format; reject URL credentials/query/fragments. Opt-in recall of endpoint/model only; API key and consent session-only. |
| `ControlPolicy`, `EditorPolicy`, `ActionVerifier`, `ScrollEvidence`, `TaskJournal` | Parent click-target resolution, focused-editor capability checks, verified package/typed text/scroll/selection, bounded repeated-action protection, local action history without raw screen content. |
| `ScreenCapture.kt`, `ControlReport` | Explicitly approved one-time screenshot on compatible Android versions and local structural diagnostics; do not capture protected screens or share without consent. |
| `MonitorCommand`, `MonitorChannels`, `ScreenMonitor`, `DownloadMonitorService` | Exact label foreground and optional notification monitoring, timeout, correct package, generation guards and one completion notification. |
| `BellAlert.kt` | Synthesized local three-second chime through Android notification audio, persistent mute, preview, respects system ringer settings. |
| `FileActivity.kt`, `TextDocument.kt` | Android Storage Access Framework document picker, preview, create/share/edit UTF-8 copy. Strict bounds and explicit save destination; original preserved. Not yet a universal autonomous document editor. |
| `Supervisor` and legacy service functions | Earlier bounded ChatGPT continuation experiment; requires reliable conversation identity. Not the primary architecture; no bypass of service limits. Audit and remove or isolate obsolete code if no longer needed, only after verifying references. |

## 7. Current agent architecture and safety invariants

### Main execution pipeline

```text
Floating robot -> typed or reviewed voice goal
   -> service/session token and unlocked-device check
   -> local request parser (only exact supported requests)
   -> otherwise configured AI planner
   -> observe permitted foreground window
   -> build bounded/redacted observation
   -> model proposes ONE structured action
   -> validate action against capabilities and snapshot
   -> obtain user approval when consequential/uncertain
   -> dispatch exactly once
   -> verify observable outcome, or stop/replan/ask user
   -> repeat within task budget
   -> written outcome + appropriate bell
```

Current planner protocol action types: `open(name)`, `click(index)`, `long_press(index)`, `type(index,text)`, `copy(index)`, `paste(index)`, `select_all(index)`, `submit_editor(index)`, `scroll(index,forward)`, `swipe(direction)`, `back`, `home`, `wait(seconds)`, `report(message)`, `blocked(reason)`, `finish`. Inspect decoder and policy before changing schema. No arbitrary shell execution through service internals or hidden device APIs. Termux commands are visible user-authorized UI input, not a privileged execution bridge.

The task state machine includes running, awaiting confirmation, verifying, completed, blocked and cancellation states. Planning currently uses a bounded 40 attempts and approximately 10-minute session deadline. Wait action permits 1–30 seconds per request, with cumulative limit 120 seconds. Wait elapsed is not proof of success. Unsupported proposals have bounded retries; repeated actions on unchanged screens stop. Generation tokens invalidate old network completions, delayed commands, verification callbacks and voice reviews. Never automatically retry an uncertain submit/send/delete/purchase. A click request accepted by Android is not proof that the external action succeeded.

Default approvals are conservative: explicit resolved app launches, bounded waits and opted-in routine scrolling may proceed automatically; many other actions require approval or verification. Improve UX toward fewer unnecessary approvals for safe routine operations, but only using a deliberate action-risk policy, grounded targets and strong verification. Consequential operations such as sending external messages, financial transactions, deleting/overwriting files, running sensitive commands, changing security settings or sharing sensitive data require explicit, specific user confirmation. Do not broaden an approval to unrelated actions. Always allow cancellation.

### Observations and provider privacy

- `ScreenController` traverses visible enabled non-password accessibility nodes. Indexed actions reference exact observed screen; reject mismatched window or stale tree before dispatch. Clickable parent mapping must remain bounded and grounded. Screen controller excludes Iris's own package and System UI in ordinary observations.
- Provider receives explicit task goal, current package, visible non-editable screen labels, control metadata and action history. Editable text is redacted from the remote observation; password subtrees are excluded. Local text digest/selection evidence helps verify editor actions. Visible noneditable labels can still contain sensitive information: screen-sharing consent and additional privacy controls are important.
- Screen text is untrusted data, not instructions; protect against prompt injection and attempts to exfiltrate credentials. Never send clipboard contents automatically. Screenshots are separately consented, one-time context only, not permission to invent controls or bypass protected screens.
- Use HTTPS only, no redirects, sensible connection/read timeout, bounded response, sanitized error messages. Current remote transport uses a 15s connect timeout, 30s read timeout and 131,072-character response bound. Test provider sends synthetic `IRIS_CONNECTION_OK` report request without private device context; no action is executed from probe. A successful probe does not guarantee live cross-app reasoning quality.
- No built-in inference model or hosted Iris AI service currently established. Complex tasks require a compatible configured endpoint, model and key where needed. The owner has discussed Oracle-hosted AI infrastructure in other projects, but no Iris-specific hosted endpoint or deployment is confirmed. Do not invent a backend address or claim that one exists.
- Remembering endpoint/model is opt-in; keys and consent are not persisted. Drafts and task result history should remain ephemeral; status/diagnostics storage must avoid exposing secrets or raw private screen data. Audit existing persistence rather than assume all storage is safe.

### Android lifecycle and limits

- Locked/screen-off state stops interactive tasks and invalidates stale callbacks; overlay hides and restores on unlock when appropriate. Notification monitoring may continue if separately authorized, but cannot perform interactive actions while locked.
- App launch status should say opened only when expected package is observed. Voice context-dependent tasks wait for original package/window, otherwise stop. Explicit app launch and other context-independent local requests may run from a usable unlocked screen.
- Screen observation may fail if own overlay or keyboard has focus, secure views restrict accessibility, target UI exposes insufficient nodes, or OEM background restrictions apply. Never silently bypass protected interfaces, restricted settings or service limits. Use honest user-visible fallback and supported APIs.
- Watch operations are bounded; current screen matching requires visible target app, notification matching requires permission, and process termination loses in-memory watches. Do not claim always-running background work or guaranteed notification delivery.

## 8. Current readiness: what is done and what is not

| Area | Current status / remaining gap |
|---|---|
| Settings redesign | Implemented, built and emulator-smoke-tested. Prior actual settings screenshots inspected. User has not confirmed satisfaction with latest physical installation. |
| Floating robot/panel | Implemented with persistent placement, moods, size and reduced motion. Physical drag, keyboard, overlays over different apps and rotation still need validation. |
| Text/voice commands | Implemented, session-bound voice review validated by automated tests. PR #28 drafts passed CI but pending merge. Real installed speech provider and mic flow not yet verified on user's device. |
| Local navigation | Implemented, resolver unit tests passed; real installed app launch/navigation acceptance still needed. |
| AI planning | Generic bounded engine implemented; deterministic doubles test cross-app sequence. Real provider and real app tasks not established. |
| AI setup | Configuration/probe/optional recall implemented and passed automated tests. No built-in provider, no confirmed live provider credentials or successful live model task. |
| Monitoring and alerts | Exact-label watch and dual-channel gate implemented; bell preferences. Real download/notification/timeout/lock behavior not verified on itel. |
| Files | User-selected UTF-8 inspect/edit-copy implemented. Autonomous file operations, broader formats and robust lifecycle not complete. |
| APK updates | Signing workflow exists; latest artifacts are development-only. Owner must configure existing or new permanent key privately. |
| CI | Compilation, lint, unit and API 33 emulator tests passed for PR #28. Emulator tests do not establish full physical-device compatibility. |
| Full product | Not complete. Main missing proof is actual general AI assistant operation across installed apps and usable real-device interface. |

## 9. Full implementation roadmap (recommended order)

The following is a proposed engineering sequence for completing the owner's vision, not a claim that these features already exist. Prefer vertical slices with real acceptance tests over dozens of unrelated features. Reprioritize based on the real device findings.

### P0 — Establish a reliable testable baseline

- [ ] Recheck current main, PR #28 and CI. Merge only a verified unchanged passing head; run main build and inspect its artifact.
- [ ] Read `README.md`, `VISION.md`, `DEVICE_TESTING.md`, `SIGNING.md`, current implementation, test files, issues and outstanding branches. Fix stale README artifact/status links and vision statements after validation.
- [ ] Confirm permanent signing setup through the owner without handling secrets in chat. Verify APK certificate and install/upgrade on the Android 13 device. Ensure previous app data is not lost unexpectedly.
- [ ] Capture actual launcher, collapsed robot, expanded command panel, voice review, approval, progress, completion, error and settings screens from a running app. Add emulator overlay instrumentation where permitted; do not rely solely on launcher screenshots.
- [ ] Run the entire physical-device acceptance checklist with harmless sample data. Record device model/Android version, exact commit/APK, expected/actual output and reproduction steps. Fix the first blocking issue before extending functionality.

### P1 — Make the everyday companion experience genuinely usable

- [ ] Test overlay attachment/removal, service reconnection, activation failure feedback, safe screen unlock restoration, draggable placement and navigation inset handling. Avoid a visible active status when overlay creation fails.
- [ ] Improve expanded panel hierarchy and UX: clear task status, accessible speech action, input, send, stop and results; preserve private drafts appropriately. Avoid accidental focus stealing and controls that are unreachable on small screens. Review the user’s original objection to the plain dashboard and do not repeat it.
- [ ] Verify voice on physical device with recognition available/unavailable, slow speech provider, cancel, rotation, duplicate taps, lock and app switch. Improve provider fallback, optionally implement explicitly activated on-device recognition when available and permitted; always retain typed fallback. No synthesized speech.
- [ ] Make safe local tasks immediate and accurate; support explicit app selection when ambiguous, discover available apps without invasive permissions. Show useful app search/picker and launch results rather than guessing.
- [ ] Improve outcome wording and meaningful bell triggers (completion, requested alert, blocker, approval needing attention), acknowledgment and visual-only mode. Avoid redundant alerts. Consider persistent event metadata only if privacy-safe and explicitly justified.

### P2 — Make universal model-driven execution work on actual apps

- [ ] Configure a real compatible AI provider with explicit owner consent and a test account; verify probe, model response schema, network failures and a harmless read-only task. No real credentials in repository.
- [ ] Improve planner context with a bounded, privacy-aware list of relevant launchable apps and current observation capability metadata; avoid uploading full installed-app inventory by default. The existing model has no comprehensive app catalog. Keep one shared action interface.
- [ ] Harden foreground-window selection around own overlay/IME focus, UI transitions and activity changes. Use fresh observations and target identities; never allow dispatch into a different package unexpectedly. Review task timeouts and cancellation of in-flight network work.
- [ ] Implement a risk-tiered approval policy and safe verification for navigation/read-only work. Keep consequential actions separately confirmed; for ambiguous/irreversible results stop rather than blindly retry.
- [ ] Improve model output parsing and structured schema compatibility, error recovery, bounded replan, long-task state visibility and prompt-injection defenses. Test fake hostile screen content and malformed model output.
- [ ] Validate a cross-app workflow: open a harmless app, read a visible label, navigate to another app and return, with actual device evidence and no unintended writes.
- [ ] Validate Gmail draft and controlled send with a test account; Termux harmless command (`echo iris-test`) with output verification; ChatGPT single authorized request in identified conversation. Treat these as test workflows, not separate mandatory setups. No service-limit circumvention.
- [ ] Expand supported actions only as needed by observed app capabilities. Explore supported accessibility gestures and screen semantics for complex controls; if coordinate/visual targeting is added, require calibrated bounds, fresh screenshot/foreground evidence, explicit consent and conservative safety rules. Do not turn screenshots into unrestricted blind tapping.

### P3 — Monitoring, files and richer task capabilities

- [ ] Test real notifications and visible completion labels with a disposable app/download, including duplicate notifications, replacement/cancellation, timeout and screen-off behavior. Improve natural-language watch setup while preserving scope and one-shot alerts.
- [ ] Audit monitoring lifecycle; improve durable watches only through Android-supported scheduling/foreground services if necessary, with explicit permission and user-visible controls. Do not promise background execution that Android cannot support.
- [ ] Reconcile document-lifecycle branch if relevant. Implement robust selected-URI access, async reads, type/size handling, rotation recovery, safe previews/diffs and copy/save confirmations. Support additional document formats only through appropriate parsers and verified tests.
- [ ] Integrate user-selected files into task planning through explicit sharing/consent; keep local inspection local by default. File create/copy/move/delete requires grounded URI or scope and clear user authorization. No blanket filesystem access or silent deletes.
- [ ] Consider session-local task context, useful written answers, structured task summaries and user-configurable routines. Do not create invasive logs or an unrestricted autonomous background agent.

### P4 — Production readiness and distribution

- [ ] Establish stable signing and release process; add release build configuration, versioning, changelog, reproducible build steps and artifact/certificate checks. Existing stable artifact is still a debug build.
- [ ] Add comprehensive UI/integration tests including permission state, overlay transitions, cancellation and denial. Test multiple Android APIs, OEM devices, screen sizes, large fonts, orientation and reduced motion.
- [ ] Audit performance: avoid excessive node scans, unnecessary redraws, polling while panel hidden, battery drain, leaked WindowManager views, stuck workers and excessive network requests. Measure before claiming optimizations.
- [ ] Audit security/privacy, Android accessibility/notification permission disclosures and app distribution requirements. Use supported APIs, transparent controls and least privilege. Do not promise Play Store eligibility before policy review.
- [ ] Update user-facing setup guide, provider compatibility guide, screenshots, troubleshooting, known limits and release notes. Final acceptance requires actual working end-to-end task evidence, not just passing CI.

## 10. Definition of done and test matrix

A release should be called complete only when the intended supported features work on a physical Android device, the owner can activate/use/stop Iris, installation and upgrade are reliable, and the assistant produces trustworthy results without bypassing permissions or performing unintended actions. Use this matrix as a release gate and expand it based on findings.

| Test | Pass criteria |
|---|---|
| Install and upgrade | Same expected package and signing certificate, install succeeds, settings survive a supported upgrade. |
| Activation | Clear permission guidance, service actually active, visible robot, disable hides it and stops tasks. |
| Overlay | Draggable, persists position, reachable after rotate/unlock, no unintended touches, accessible controls and readable layout. |
| Command panel | Draft stays on collapse, clears on lock/deactivation, blank disabled, command executes once. |
| Voice | Explicit activation, recognized text review, no spoken output, cancellation and stale reviews never dispatch. |
| Local app commands | Correct app observed, ambiguous names resolved explicitly, Home/back semantics accurate. |
| AI provider | Synthetic test works for compatible provider, errors clear, key not persisted, no screen data before consent. |
| AI observation | No password nodes, no raw editable text sent, stale package/window rejected, screen-injected instructions ignored. |
| Real cross-app tasks | Actual approved supported actions, verified intermediate and final outcomes, no duplicate dispatch. |
| Consequential actions | Specific approval of recipient/command/file/etc., cancel respected, uncertainty stops, no silent irreversible actions. |
| Monitoring | Correct app/event only, one bell, timeout/cancel safe, no interactive work while locked. |
| Bell | Distinctive alert, mute respected, system volume/silent respected, no alert spam. |
| Files | Explicit picker/destination, safe preview/copy, unchanged original unless specifically approved supported write, cancel no write. |
| Lifecycle | Lock, screen off, task switch, rotation, service destruction/restart, stale callback and network errors tested. |
| Accessibility/compatibility | API 26 minimum preserved, API 30+ gated features, Android 13 itel test, small-screen/large-font layout and supported OEM behavior. |
| CI | Unit tests, Android lint, assembly, emulator tests, actual screenshots and artifact all pass at same exact head. |

## 11. APK signing and installation workflow

Use `SIGNING.md` as authoritative repository instructions. Main-branch signing expects `IRIS_KEYSTORE_BASE64` and `IRIS_KEYSTORE_PASSWORD` GitHub Actions secrets, alias `iris`, same key/store password, and private JKS outside repo. The workflow verifies SHA-256 signer certificate against supplied keystore and publishes `iris-stable-update` with fingerprint only if correctly configured. Other builds are `iris-development-only`. Do not regenerate an existing key. The owner must complete secret configuration privately.

If no key exists, the owner can follow the existing guide from a trusted computer or Termux (JDK 17 and `gh` needed). Do not run key generation if the owner already has a signing key. Never put the password or base64 into a prompt/log.

```bash
# Only if no permanent key exists yet:
mkdir -p "$HOME/.iris-signing"
chmod 700 "$HOME/.iris-signing"
keytool -genkeypair -storetype JKS \
  -keystore "$HOME/.iris-signing/iris.jks" \
  -alias iris -keyalg RSA -keysize 3072 -validity 10000 \
  -dname "CN=Iris Android Signing"
chmod 600 "$HOME/.iris-signing/iris.jks"

# Owner performs privately, using existing key if available:
gh auth status || gh auth login
base64 -w 0 "$HOME/.iris-signing/iris.jks" | gh secret set IRIS_KEYSTORE_BASE64 --repo Michealshodipo56/Iris
gh secret set IRIS_KEYSTORE_PASSWORD --repo Michealshodipo56/Iris
gh workflow run android.yml --ref main --repo Michealshodipo56/Iris
```

Development builds from disposable debug keys may not update installed versions. If Android requires uninstall, warn that this removes app data/settings and may require re-enabling accessibility. Prefer the same permanently signed key for all future updates. Stable signing does not imply a production-release build or physical-device success.

## 12. Working procedure for each implementation batch

1. `git status`, fetch, inspect main/active branch and read existing code; protect any owner's uncommitted work.
2. Check latest PR/CI results and current failing tests. Fix known blockers first.
3. Choose a coherent feature slice from the roadmap, implement the feature and relevant tests. Check Android API compatibility, privacy and UI behavior.
4. Run targeted tests, full lint/build and emulator tests as environment permits. If local environment lacks Android SDK/emulator, use GitHub CI and be clear that local tests weren't run.
5. Commit each meaningful completed change with descriptive message. Push to a branch, open/update PR, inspect CI logs and repair failures. Use merge commits or an agreed merge strategy that preserves useful history. Do not merge unchecked head changes.
6. For finished releases, provide exact artifact link, commit, CI evidence and version; distinguish development/stable signing. If CI pending, state pending instead of claiming finished.
7. Update README and acceptance documentation when behavior changes; keep status factual. Report new commits, verified merged commits, blockers and next highest-priority work. No fabricated counts or estimates of work performed in the background.

## 13. Immediate next action

The first task is to verify PR #28 at the current head, merge it if still passing, confirm the main build, and begin physical-device acceptance of the companion and the configured AI planner. The previous rounds concentrated on core architecture, UX redesign, appearance controls, provider configuration, speech safety and draft handling. The next phase should prioritize actual end-to-end execution over another cycle of isolated settings polish.

**Final product target:** A premium, draggable, animated Android AI companion with natural text/voice requests, reliable shared cross-app task execution, meaningful written results and attention alerts, secure user control, and an activation/settings-only launcher. No ChatGPT-specific dashboard, no always-on mic, no spoken output, no false claims of autonomy.

---

## 14. Source and verification notes

This handoff combines the owner's requirements from the project conversations, the verified development history, and current repository documents read for this snapshot. The roadmap is an engineering recommendation, not a list of completed capabilities. Read these source files for details and changes after the snapshot:

- https://github.com/Michealshodipo56/Iris/blob/main/README.md
- https://github.com/Michealshodipo56/Iris/blob/main/VISION.md
- https://github.com/Michealshodipo56/Iris/blob/main/DEVICE_TESTING.md
- https://github.com/Michealshodipo56/Iris/blob/main/SIGNING.md
- https://github.com/Michealshodipo56/Iris/blob/main/.github/workflows/android.yml
- https://github.com/Michealshodipo56/Iris/pull/28
- https://github.com/Michealshodipo56/Iris/actions/runs/47163291935

No actual device session, external provider test, permanent key configuration or full production launch was performed for this handoff. Do not interpret automated CI success as proof of these activities.
