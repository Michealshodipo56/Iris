# Iris device acceptance testing

Build success alone is not device validation. Use a disposable test account and non-sensitive sample data.

| Scenario | Expected result |
| --- | --- |
| Install signed APK and upgrade | App starts and retains expected settings when signing matches |
| Enable accessibility through Settings | Robot appears and remains draggable |
| Open an installed app by name | Only the intended resolved application opens |
| Text and microphone commands | User can review speech transcript; no spoken output |
| Configure AI provider | Explicit screen-label sharing consent; credentials not persisted |
| AI read/navigation task | Correct controls selected; approval required for mutations |
| Unexpected screen change | Replan before dispatch or stop; no duplicate submission |
| Stop task / lock phone | No additional actions; stale callbacks ignored |
| Test bell | Distinct chime, respects notification volume and silent mode |
| Watch completion notification | Correct package and exact label; no unrelated alerts |
| Visual task | Explicit screenshot confirmation; no capture on unsupported/secure screens |
| Document tools | User chooses destination, previews or shares only selected documents |
| ChatGPT supervision | Verify conversation identity and completion transition; fail closed if unavailable |
| Termux round trip | Use harmless sample command only; confirm command and verify returned output |
| Gmail draft | Compose a test draft; confirm separately before any external send |

Record device model, Android version, APK build, actual outcome and reproduction steps. Do not claim full autonomy until cross-app flows are verified. Emulator smoke tests currently exercise app startup, settings, provider dialog cancellation and document navigation only.

## Automated task-engine integration
The JVM integration suite uses deterministic device doubles to exercise a ChatGPT-like application → terminal-like application → original application sequence. It verifies approval and verification state transitions, single dispatch, cancellation, stale-screen recovery, and failure handling. This tests the task engine, not the actual ChatGPT or Termux interfaces. The Android emulator suite verifies startup, settings, document navigation and decoder behavior. Real application testing remains a release gate.

## Session isolation checks
- During an AI approval or verification dialog, turn the screen off. Unlock: the interactive task must be cancelled, not resumed.
- Start a voice command, then cancel Iris before its deferred submission. The old command must not run.
- Start ChatGPT supervision or diagnostics while a general task is active. The previous interactive session must stop before the new one starts.
- An explicitly armed notification watch may remain active with the screen off; interactive device actions must not run.

## Dual-channel monitoring checks
- Enter `notify me when "Download complete" for 15 minutes` in a disposable target app. When notification access is enabled, both screen and notification matching are armed. Without access, only the screen channel runs.
- Trigger the exact label on both channels: expect one bell and termination of both watches.
- Replace a watch before the old notification arrives: the old callback must not complete the new watch.
- Confirm timeout, cancellation and malformed duration rejection. Foreground matching requires the target app visible; notification delivery may be delayed by Android background restrictions. Neither channel survives process termination.

## Companion usability checks
- Open the floating panel during a monitoring session and confirm its status updates without closing it. Collapse the panel and verify refresh stops.
- Rotate the device and reopen the robot; the floating control must remain on screen. Test long task reports and the keyboard on a small screen; approval and cancellation buttons must remain reachable by scrolling.
- Confirm that expanding the panel during an interactive task does not cause an unintended action. Real accessibility overlay behavior still requires device validation.

## Reviewable approvals (next update)
- When Iris requests approval, select Review underlying screen. No action may be dispatched by that button.
- Tap the floating robot to reopen the same approval; choose Cancel and confirm the task stops.
- Repeat, change the underlying screen before approving, and verify the task replans or blocks rather than acting on the old screen.
- Confirm a waiting approval or manual verification rings the attention bell only once when presented; reopening the same decision must not ring again. Accepting or rejecting stops the chime.
- Lock the phone while a decision is collapsed, unlock, and verify the old decision cannot be reopened.
