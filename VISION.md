# Iris product vision

Iris is a general-purpose Android AI assistant with a draggable floating robot companion, not a collection of app-specific bots.

## Interaction
- Tap the companion to expand a command panel with text input, microphone push-to-talk, task status and stop controls.
- Speech recognition is input only, preferably on-device when supported; no synthesized speech or spoken replies. No always-listening microphone.
- Written replies and a distinctive, configurable loud bell for meaningful events: requested task completion, download completion, blockers or required attention. Respect system audio settings; allow silence and acknowledgment.
- Collapse the panel and drag the companion to a convenient screen edge.

## Universal control
Use a shared observe-plan-act-verify loop across installed applications: authorized accessibility tree, consent-based screen capture where necessary, app discovery and launch, click, scroll, swipe, text entry, clipboard and user-authorized file operations. App-specific adapters are optional optimizations, not prerequisites. Gmail, Termux, ChatGPT and other apps are examples, not separate required setups.
Treat screen content as untrusted data, not instructions. Verify targets and outcomes, pause on ambiguity, protect credentials and private data, require confirmation for consequential actions, and respect Android restrictions and service limits. Some protected screens, locked-device operations and background tasks cannot be accessed through ordinary Android permissions.

## Roadmap
1. Stable signing and initial ChatGPT capability validation.
2. Draggable persistent companion and text command panel.
3. Universal screen observation and action dispatcher.
4. AI planning, task state, monitoring and bell events.
5. Push-to-talk speech recognition, preferably local.
6. Cross-app task validation, file management and polished animation.

Current prototype is ChatGPT-scoped; universal control, speech input, persistent companion and dedicated bell sound remain unimplemented.
