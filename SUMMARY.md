# Iris handoff
Initial native Android prototype, Kotlin, API 26+, no backend or credentials required. User explicitly enables accessibility and starts a bounded session from a floating overlay in a chosen ChatGPT conversation. Uses accessible nodes only; English selectors are experimental. Stable visible content, cooldown, duplicate fingerprint tracking, stop button, 10 sends and 30-minute deadline. Ask the coding agent to report IRIS_DONE or IRIS_BLOCKED when appropriate; these markers are heuristics, not verified completion. Do not bypass service limits. Android accessibility actions documented at https://developer.android.com/reference/android/accessibilityservice/AccessibilityService .
Build: Gradle 8.9, JDK17, SDK35; GitHub Actions publishes debug APK on success.
Physical device testing required: confirm selectors, busy state, draft preservation, session behavior and stop controls. No claim of verified end-to-end operation.

## Follow-up implementation
Configurable 1–30 submissions and 5–120 minute sessions; requires observed busy-to-idle transition after submission. Stops on device lock, screen off, missing active root or changed window ID. Stores only last status locally. Same-window chat switching remains unresolved. See docs/DEVICE_TEST.md before unattended operation.

## Latest changes
Conversation title resource-ID checks fail closed; titles are not unique IDs. Diagnostic mode captures structural accessibility metadata and known control labels locally, with a user-triggered copy action. Draft protection and cooldown tests added. DeviceAction/DeviceAdapter contracts and an explicit Android app-launch adapter exist; general automation and Termux are not yet wired into the UI. Build and device validation remain outstanding.
