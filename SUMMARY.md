# Iris handoff
Initial native Android prototype, Kotlin, API 26+, no backend or credentials required. User explicitly enables accessibility and starts a bounded session from a floating overlay in a chosen ChatGPT conversation. Uses accessible nodes only; English selectors are experimental. Stable visible content, cooldown, duplicate fingerprint tracking, stop button, 10 sends and 30-minute deadline. Ask the coding agent to report IRIS_DONE or IRIS_BLOCKED when appropriate; these markers are heuristics, not verified completion. Do not bypass service limits. Android accessibility actions documented at https://developer.android.com/reference/android/accessibilityservice/AccessibilityService .
Build: Gradle 8.9, JDK17, SDK35; GitHub Actions publishes debug APK on success.
Physical device testing required: confirm selectors, busy state, draft preservation, session behavior and stop controls. No claim of verified end-to-end operation.

## Follow-up implementation
Configurable 1–30 submissions and 5–120 minute sessions; requires observed busy-to-idle transition after submission. Stops on device lock, screen off, missing active root or changed window ID. Stores only last status locally. Same-window chat switching remains unresolved. See docs/DEVICE_TEST.md before unattended operation.

## Latest changes
Conversation title resource-ID checks fail closed; titles are not unique IDs. Diagnostic mode captures structural accessibility metadata and known control labels locally, with a user-triggered copy action. Draft protection and cooldown tests added. DeviceAction/DeviceAdapter contracts and an explicit Android app-launch adapter exist; general automation and Termux are not yet wired into the UI. Build and device validation remain outstanding.

## Physical device findings
CI run 46302803144 passed compilation, tests, lint and APK upload. User installed and launched APK and captured ChatGPT accessibility tree. Compose nodes expose no resource IDs in the report; one editable EditText exists, but no recognized send/stop labels. Automatic mode remains fail-closed. Expanded diagnostics include screen bounds, numeric action IDs and text/description presence without collecting their contents. Next validate controls in a disposable conversation with a draft and during generation.

## Product direction clarification
See VISION.md: Iris is a general-purpose floating Android assistant, text-only, no voice features. Audible bell alerts for attention. ChatGPT is only the initial adapter. BellAlert foundation added; not yet wired to task events. Persistent companion and signing remain pending.

## Latest product clarification (supersedes earlier text-only input)
Iris accepts typed commands and optional push-to-talk speech recognition, but never speaks. A draggable corner robot expands into the command panel. A distinctive bell signals meaningful completion, monitoring events or required attention. Universal screen-driven control across apps is the primary architecture; app-specific adapters are optional. See VISION.md. These are requirements, not completed features.

## Universal controller foundation
ScreenController.kt provides in-memory screen snapshots, indexed click/type/scroll, back and home. It rejects stale snapshots, locked devices and password fields. It is not yet connected to an AI planner. Existing accessibility package filtering must be reviewed before cross-app validation. CompanionOverlay is a prototype text panel, not final robot. Signing requires private secrets. CI/device verification pending.

## Cross-app foundation
Removed ChatGPT-only accessibility package filter, added launcher-intent package visibility and exact-match AppLauncher. Floating panel supports explicit Open <app name> commands; launch request is not verified completion. General AI planning remains pending. CI and physical testing pending.

## Task execution foundation
TaskEngine defines typed universal actions, a 40-step bound, explicit approval for every action in this initial conservative policy, cancellation, and separate verification state. It is not wired to the UI or a model yet; completion verification must be supplied by the future planner. No autonomous task execution is claimed. Build verification pending.

## Planner contract
Planner.kt defines a provider-independent suspend interface and bounded JSON action decoder. TaskEngine now retains the explicit goal and requires confirmation of proposed completion. No provider network connection or autonomous loop is implemented yet. CI pending.

## Remote planner transport
RemotePlanner supports caller-configured HTTPS OpenAI-compatible chat completions, bounded responses, timeouts, no redirects, strict action decoding and omission of editable field labels. Screen labels may still contain sensitive information: explicit consent and provider settings must precede activation. No endpoint or credentials configured; no UI wiring or live model test yet. Invoke on worker thread. CI pending.

## Planner session coordinator
PlannerSession runs model requests on a worker thread and returns proposals to the main thread, invalidates late results after cancellation, and requests the next action only after verification. UI approval, provider configuration and concrete verification remain to be wired. CI not verified.

## Integrated AI prototype
Provider settings are session-only and consent gated. Voice commands use Android speech recognition. AI task UI supports approval and manual verification; app launches and supported text entry have automatic postcondition checks. Resolved app launches during an authorized AI task no longer require separate approval; other actions still do. CI and physical testing remain pending.

## Companion and attention sound
RobotView provides a native animated draggable robot. BellAlert synthesizes a distinctive repeated two-tone chime locally using notification audio volume and respecting silent/vibrate mode. Existing test/silence controls remain. Physical sound and build verification pending.

## Gesture support
Added bounded directional swipes through Android AccessibilityService, requiring approval and fresh matching screen snapshots. Dispatch acceptance is not proof of completion; manual verification remains required. Build and device verification pending.

## Visual tasks and build baseline
Android CI run 46421112621 passed tests, lint and APK assembly at validation PR #1, before document creation and visual changes. PR #1 merged. `Visual task <goal>` now requests explicit one-shot screenshot-sharing consent, captures on Android 11+, checks the screen snapshot before and after, compresses a JPEG in memory and sends it only on the first planning request to a compatible vision provider. Subsequent requests use accessibility labels. No screenshot history or automatic coordinate clicks. Cancelled queued requests are discarded. New visual code needs compilation and physical-device testing; full-display screenshots may contain sensitive information. Existing document creation is also pending build verification.

## Latest validated baseline and recovery
PRs #2–#5 merged after passing Android CI. Build 46449659214 contains the redesigned companion, bounded task journal, configurable completion watches and visual tasks. The screen-recovery branch adds up to three replans for changed same-app observations before dispatch. Changed application or missing observation blocks the action. Uncertain dispatched actions are never automatically retried; verification and consequential-action approval remain required. Physical device testing is outstanding.
