# Permanent APK signing

Android requires updates to use the same package identity and signing certificate. GitHub-hosted runners otherwise generate disposable debug keys. Do not install development-only builds over stable builds.

## One-time owner setup

Run these commands on a trusted computer or in Termux with Java 17 and GitHub CLI installed. Keep the key in private storage, outside the repository. Never paste the key, its base64 representation, or its password into chat, issues, logs, or commits.

```sh
mkdir -p "$HOME/.iris-signing"
chmod 700 "$HOME/.iris-signing"
keytool -genkeypair -storetype JKS \
  -keystore "$HOME/.iris-signing/iris.jks" \
  -alias iris -keyalg RSA -keysize 3072 -validity 10000 \
  -dname "CN=Iris Android Signing"
chmod 600 "$HOME/.iris-signing/iris.jks"
```

Choose a strong password when prompted. Press Enter when asked for the key password to use the same password as the keystore. Do not overwrite or regenerate an existing signing key.

Authenticate GitHub CLI using your owner account, then upload directly to GitHub Actions secrets:

```sh
gh auth status || gh auth login
base64 -w 0 "$HOME/.iris-signing/iris.jks" | gh secret set IRIS_KEYSTORE_BASE64 --repo Michealshodipo56/Iris-
gh secret set IRIS_KEYSTORE_PASSWORD --repo Michealshodipo56/Iris-
```

Enter the keystore password privately when prompted. Back up the keystore and password securely, separately from the repository. Losing the key may prevent future updates.

After the signing workflow is merged into main, trigger Android CI:

```sh
gh workflow run android.yml --ref main --repo Michealshodipo56/Iris-
```

Or open Actions → Android CI → Run workflow → main.

## Installing and updating

- Download only the **iris-stable-update** artifact from a successful main-branch run for regular updates. It includes the APK and a signing certificate fingerprint.
- **iris-development-only** artifacts use disposable debug keys and are intended for development testing, not upgrades.
- The workflow checks the actual APK certificate against the supplied keystore before publishing a stable artifact.
- If you previously installed Iris using a disposable key, you will likely need to uninstall it once, which removes app-local data and settings. Install the first permanently signed APK, enable accessibility again, and use subsequent stable artifacts without uninstalling.
- Keep the exact same keystore and alias for future builds. Do not replace the key just to fix an installation issue. Compare certificate fingerprints if an upgrade fails.

The stable artifact is still a debug build for internal testing, not a production release. Permanent signing does not establish real-device compatibility.
