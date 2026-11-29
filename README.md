# Iris

Android personal automation companion. Initial milestone: user-started, bounded ChatGPT continuation in the active conversation, with explicit stop controls and no bypass of service limits. Future adapters: Termux, files, email, voice and general device actions.

Development status: prototype; physical-device validation required.

## Install and test
1. Open https://github.com/Michealshodipo56/Iris-/actions and select a successful Android CI run.
2. Download iris-debug, extract the ZIP and install the APK. Allow installation from your chosen source only if needed.
3. Enable Iris in Android Accessibility settings. Android may require allowing restricted settings for sideloaded apps; do not bypass managed-device restrictions.
4. Open a disposable ChatGPT conversation and run Inspect ChatGPT controls first. Review the local report.
5. Follow docs/DEVICE_TEST.md. Start with one submission and supervise it. Stop if any unexpected behavior occurs.

Build locally with JDK 17, Android SDK 35 and Gradle 8.9: gradle testDebugUnitTest lintDebug assembleDebug.

No successful build or physical-device test has been verified yet. Termux and general-purpose automation are future work.
