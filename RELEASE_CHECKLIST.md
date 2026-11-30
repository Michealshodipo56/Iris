# Iris release checklist

Iris is a prototype. A passing CI run does not establish reliable real-app automation.

## Build and signing

- Use a successful **main** branch Android CI run. Pull request artifacts use temporary development signing, not the private signing key.
- To make upgrades possible, create a private signing key on a trusted machine and retain an encrypted backup. Do not commit or share the keystore or password.
- Configure GitHub Actions repository secrets named `IRIS_KEYSTORE_BASE64` (base64-encoded keystore) and `IRIS_KEYSTORE_PASSWORD`. The key alias is `iris`; the key and store passwords must match.
- Run Android CI on main. The `apk-build-evidence` artifact contains the signature verification, certificate fingerprint, SHA-256 checksum, package metadata and build identity. Compare the certificate fingerprint with the previous installed build.
- Development signing is allowed for local testing only. If the installed APK uses a different key, Android will reject an in-place upgrade. Uninstalling erases local app settings and may require granting accessibility again.

## Acceptance gates

- [ ] Verified APK signature and checksum
- [ ] Stable signing confirmed for in-place upgrade
- [ ] Unit tests, Android lint and Android 13 emulator tests pass
- [ ] Floating robot and voice input validated on a physical phone
- [ ] Real-app task execution and cancellation validated
- [ ] ChatGPT conversation identity and generation completion verified
- [ ] Harmless Termux command round trip verified
- [ ] Screen/notification monitoring and attention bell validated
- [ ] User-approved screenshot and provider privacy checks completed

See [DEVICE_TESTING.md](DEVICE_TESTING.md) for detailed scenarios. Record results against the exact build. Do not mark a gate passed based on a simulated workflow alone.
