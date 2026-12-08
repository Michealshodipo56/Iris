# Iris

Android floating AI companion for user-directed device tasks. Iris combines text and push-to-talk commands, accessibility-based controls, optional screenshots, bounded task planning and monitoring, and a distinctive attention bell. No spoken responses.

## Current status

Prototype for Android 8+ (visual tasks and editor submission require Android 11+). Android compilation, lint, unit tests and Android 13 emulator smoke tests passed on the wake-phrase branch in [CI run 48025839709](https://github.com/Michealshodipo56/Iris/actions/runs/48025839709). Real-app automation, wake detection with a detector key, and physical-device behavior remain unverified. The task engine requires approval for consequential actions and stops on uncertain execution.

## Using Iris

1. Download the APK artifact from the [latest successful main-branch Android CI run](https://github.com/Michealshodipo56/Iris/actions/workflows/android.yml), extract and install. A development build may not update an APK signed by another key; uninstalling an incompatible older build removes app data. For regular upgrades use the iris-stable-update artifact after completing [permanent signing setup](SIGNING.md).
2. Open Iris settings and tap Activate Iris. Enable the Iris accessibility service in Android settings. Return to your apps; the draggable companion is the primary interface. Turn Iris off from the launcher settings whenever you want. Appearance & position lets you adjust the companion size, disable animation or reset its saved position. Attention bell lets you mute future alerts without affecting visual status.
3. Tap the floating robot, then speak or type a request. Unsent text stays in memory while the panel is collapsed; clear it explicitly or lock the phone to discard it. Try `please open Calculator`, `show installed apps`, `go back`, or `close this app`. These simple requests do not require an AI provider. Try `help`, `what app is open`, `scroll down` or `scroll up` as well. Local scrolling requires a single supported list and reports uncertainty instead of guessing. Closing an app returns to Home; it does not force-stop its process.
4. Choose Gemini, OpenRouter, Groq, OpenAI or a custom HTTPS chat-completions provider in Iris settings for AI planning. Add its model-provider key, browse and select a model, and test the connection with a synthetic request. The API key can optionally be stored encrypted on this phone; consent for sharing screen labels must be granted for each connection. Privacy & diagnostics can forget providers and keys.
5. Optional hands-free activation: open **Wake phrase**, leave the default **Hey Iris** or enter another English phrase, add a separate Picovoice detector access key, and tap **Start listening**. Grant microphone and notification permission. Iris trains the phrase model once and listens on device while the microphone foreground notification is visible. After the wake phrase, say a simple request such as `open Instagram`, `close this app`, or `close` to turn Iris off. Recognized offline commands run without another tap or AI model call; compound requests remain for review. Stop from the notification or settings. Listening stays off after a restart until started from the visible Iris app. Wake-to-action timing and battery life have not been validated on a physical phone.
6. Try a non-sensitive read-only task. Review every action and result. For a local capability report in another app, enter `inspect screen`, then open Iris settings and View control report.
7. Use `watch "Download complete" for 15 minutes` for exact-label foreground monitoring. Optional notification access supports notification watches. Use `notify me when "Download complete" for 15 minutes` to monitor both sources when available; the first match ends both watches.
8. For a one-time screenshot, enter `visual task` followed by your goal; approve screen sharing explicitly.
9. Use Stop current task to cancel. See [device acceptance tests](DEVICE_TESTING.md) before relying on cross-app automation.

The launcher screen is for assistant activation and settings, not a ChatGPT controller. Compound requests use the configured AI provider and Android's available controls. Real-device acceptance is still required.

## Build

JDK 17, Android SDK 35 and Gradle 8.9.

```sh
gradle testDebugUnitTest lintDebug assembleDebug
gradle connectedDebugAndroidTest
```

GitHub Actions publishes build artifacts and emulator reports. Only main-branch builds verified against the owner's private signing key are published as iris-stable-update; other builds are labeled iris-development-only. See [SIGNING.md](SIGNING.md).
