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

## Local document editing
Choose a disposable UTF-8 text file, select Edit and save a copy, make a small change, and save to a new location using the Android picker. Verify both the new content and unchanged original. Cancel the picker and verify no write occurs. Try a larger or invalid UTF-8 document and confirm editing is refused. No document contents are sent to the AI provider by this utility.

## Companion-first acceptance
- Install the redesigned build, open the launcher settings, and confirm there are no app-specific automation controls. Tap Activate Iris and grant accessibility through Android Settings.
- Verify the activation status updates on returning to Iris. Leave settings, drag the companion over a different app, and tap it to open its text/voice panel.
- With no AI provider, request "please open Calculator", "go back", "close this app" and "show installed apps". Confirm the displayed launch status only says opened when the intended package is observed.
- Configure a provider explicitly for a compound task; verify that compound requests are not consumed by simple local launch parsing.
- Turn the screen off, wake it with and without a lock, and verify that the companion reappears only when unlocked. Turn Iris off and verify it disappears and active tasks stop.
- Record actual screenshots of the launcher and overlay. A CI pass is not a substitute for inspecting the physical-device interface.

## Companion preferences
- Drag Iris to a different edge, collapse/reopen the panel, and restart the accessibility service. The saved position should remain proportionally consistent.
- Rotate the unlocked phone; the collapsed robot must remain reachable. Expand and close a panel after rotation to restore the new placement.
- Change size and reduce motion through Appearance & position. Verify settings persist across app restarts. Reset position returns the robot near the right edge.
- Mute the attention bell, trigger a completion alert, and check that the visual status still changes without sound. Preview sound must respect system silent mode.

## Voice review and app restoration
- Open a non-sensitive app, tap Iris and Speak. Review the transcript before sending. Context-dependent requests should resume only after the originating app/window is observed again.
- Rotate during voice review; the draft should remain in memory. Cancel, then start another review. An earlier review cannot execute a new command.
- Lock the device during voice review; unlock and attempt to submit. The expired request must not run. Start a fresh request instead.
- Switch to another app during voice review. Context-dependent commands must stop if the original window cannot be verified; simple explicit app launches and Home may proceed from a usable unlocked screen.
- Confirm speech-provider fallback and duplicate microphone-tap handling. No background microphone monitoring is enabled.

## Unsent command drafts
- Type a request, close the panel, and reopen it. The draft should remain without execution.
- Clear the draft and verify Send is disabled. Send a valid request once; reopening the panel must not replay or retain it.
- Lock the phone with an unsent draft, unlock, and reopen Iris. The draft must be empty.

## Offline navigation
- Without configuring an AI provider, open a scrollable app and ask Iris to scroll down. It should move only one uniquely identified supported list.
- Try a screen with two eligible lists, or one with no available scrolling. Iris must report a blocker instead of guessing.
- Ask what app is open and verify the displayed package. Ask help to view the local commands.
