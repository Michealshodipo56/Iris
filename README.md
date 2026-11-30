# Iris

Android floating AI companion for user-directed device tasks. Iris combines text and push-to-talk commands, accessibility-based controls, optional screenshots, bounded task planning and monitoring, and a distinctive attention bell. No spoken responses.

## Current status

Prototype for Android 8+ (visual tasks and editor submission require Android 11+). Android compilation, lint, unit tests and Android 13 emulator smoke tests passed in [CI run 46478177066](https://github.com/Michealshodipo56/Iris-/actions/runs/46478177066). Real-app automation, including ChatGPT and Termux, remains unverified. The task engine requires approval for consequential actions and stops on uncertain execution.

## Install and try

1. Download the [validated APK archive](https://github.com/Michealshodipo56/Iris-/actions/runs/46478177066/artifacts/15405633228), extract and install. Development signing may require uninstalling an older incompatible build; uninstalling removes app data.
2. Enable Iris in Android Accessibility settings. Respect device restrictions and keep the device unlocked during interactive tasks.
3. Tap the floating robot. Try `open Calculator` (use the exact installed application name).
4. Configure a compatible HTTPS chat-completions provider in Iris settings for AI planning. Read the screen-sharing consent; API credentials are session-only.
5. Try a non-sensitive read-only task. Review every action and result. For a local capability report in another app, enter `inspect screen`, then open Iris settings and View control report.
6. Use `watch "Download complete" for 15 minutes` for exact-label foreground monitoring. Optional notification access supports notification watches. Use `notify me when "Download complete" for 15 minutes` to monitor both sources when available; the first match ends both watches.
7. For a one-time screenshot, enter `visual task` followed by your goal; approve screen sharing explicitly.
8. Use Stop current task to cancel. See [device acceptance tests](DEVICE_TESTING.md) before relying on cross-app automation.

The ChatGPT continuation supervisor is separate from general AI tasks and requires verified conversation identity. It does not circumvent service limits.

## Build

JDK 17, Android SDK 35 and Gradle 8.9.

```sh
gradle testDebugUnitTest lintDebug assembleDebug
gradle connectedDebugAndroidTest
```

GitHub Actions publishes build artifacts and emulator reports. A private signing key is required for stable APK upgrades.

## Provider troubleshooting

If AI planning fails, check that the configured HTTPS URL is the full chat-completions endpoint, the model supports the requested input format, and the API key has access. The provider diagnostics update distinguishes authentication, model/endpoint, quota, network, timeout and malformed-response failures. Iris does not retry failed submissions or work around provider limits. No API key or raw remote error body is included in the status messages.

## Next release gate

The latest validated debug build is ready for supervised physical-device testing, not a production release. First test the robot and local `open Calculator` and `inspect screen` commands without an AI provider. Then configure a provider and test a harmless read-only task, followed by a manually approved cross-app workflow. Send only the redacted control report and reproduction steps if a control fails. Do not include private screen text or keys.
