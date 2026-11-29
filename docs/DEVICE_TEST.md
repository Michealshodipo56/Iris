# Device acceptance tests

Install the debug APK from Actions after CI passes. Enable Iris accessibility manually. Open a disposable ChatGPT conversation and use a harmless continuation prompt. Start with one submission.

- Verify overlay starts and stops correctly.
- Verify existing drafts are never overwritten.
- Verify generation prevents submission and a stable idle screen permits it.
- Verify a new response is observed before another submission.
- Verify switching apps, locking the screen, and changing windows stops the session.
- Verify same-window conversation switches; this is a known unresolved risk, so do not switch chats during a session.
- Verify service-limit and completion markers stop the session.
- Record Android version, app version and last session status; do not share private conversation content.

Do not use unattended until these checks pass. English accessibility labels are unverified. Window ID is not a conversation ID.
