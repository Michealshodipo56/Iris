package com.iris.assistant

/** One verified action per observation. The planner cannot execute Android actions directly. */
class TaskEngine(private val screen: DeviceControls, private val apps: ApplicationControls) {
    sealed interface Action {
        data class Open(val name: String): Action
        data class Wait(val seconds: Int): Action
        data class Click(val index: Int): Action
        data class LongPress(val index: Int): Action
        data class SubmitEditor(val index: Int): Action
        data class SelectAll(val index: Int): Action
        data class Type(val index: Int, val text: String): Action
        data class Scroll(val index: Int, val forward: Boolean): Action
        data class Clipboard(val index: Int, val operation: String): Action
        data class Swipe(val direction: String): Action
        data object Back: Action
        data object Home: Action
        data class Report(val message: String): Action
        data class Blocked(val reason: String): Action
        data object Finish: Action
    }
    enum class State { IDLE, RUNNING, AWAITING_CONFIRMATION, VERIFYING, COMPLETED, BLOCKED, CANCELLED }
    var state = State.IDLE
        private set
    private var steps = 0
    private var replans = 0
    private var waitedSeconds = 0
    private var goal: String = ""
    fun currentGoal(): String = goal
    private var pending: Pair<Action, ScreenController.Snapshot?>? = null
    fun start(instruction: String) {
        require(instruction.isNotBlank() && instruction.length <= 10000)
        check(state !in setOf(State.RUNNING, State.AWAITING_CONFIRMATION, State.VERIFYING))
        goal = instruction; steps = 0; replans = 0; waitedSeconds = 0; pending = null; state = State.RUNNING
    }
    fun cancel() { pending = null; goal = ""; state = State.CANCELLED }
    fun observe(): ScreenController.Snapshot? = screen.observe()
    fun propose(action: Action, snapshot: ScreenController.Snapshot?): State {
        if (state != State.RUNNING) return state
        if (action is Action.Blocked) { pending = null; state = State.BLOCKED; return state }
        if (action is Action.Wait && (action.seconds !in 1..30 || waitedSeconds + action.seconds > 120)) { state = State.BLOCKED; return state }
        if (steps >= 40) { state = State.BLOCKED; return state }
        if (action == Action.Finish) { pending = action to snapshot; state = State.AWAITING_CONFIRMATION; return state }
        // Conservative initial policy: all mutations require explicit approval.
        pending = action to snapshot
        state = State.AWAITING_CONFIRMATION
        return state
    }
    fun approvalDescription(action: Action): String {
        val snapshot = pending?.takeIf { it.first == action }?.second
        fun target(index: Int): String {
            val item = snapshot?.elements?.getOrNull(index) ?: return "control " + index
            return if (item.editable) "editable field " + index
                else item.label.take(160).ifBlank { item.role.substringAfterLast('.') + " " + index }
        }
        val description = when(action) {
            is Action.Open -> "Open application: " + action.name
            is Action.Wait -> "Wait " + action.seconds + " seconds, then inspect the screen again"
            is Action.Click -> "Tap: " + target(action.index)
            is Action.LongPress -> "Long press: " + target(action.index)
            is Action.SubmitEditor -> "Submit focused editor using its Enter action: " + target(action.index) + "\nThis may execute a command, send a message or submit a form. Review the current text before approving."
            is Action.SelectAll -> "Select all text in " + target(action.index)
            is Action.Type -> "Replace text in " + target(action.index) + " with:\n" + action.text
            is Action.Scroll -> "Scroll " + (if(action.forward) "forward" else "backward") + " in " + target(action.index)
            is Action.Clipboard -> (if(action.operation == "copy") "Copy from " else "Paste into ") + target(action.index)
            is Action.Swipe -> "Swipe " + action.direction
            Action.Back -> "Go back"
            Action.Home -> "Return to home screen"
            is Action.Report -> "AI-reported result (review before confirming completion):\n" + action.message
            is Action.Blocked -> "AI-reported blocker: " + action.reason
            Action.Finish -> "Confirm that your requested task is complete"
        }
        val preview = if (action is Action.SubmitEditor || action is Action.Click || action is Action.LongPress) {
            snapshot?.elements?.filter { it.editable && it.label.isNotBlank() }?.take(8)
                ?.joinToString("\n") { "Field ${it.index}: " + it.label.take(800) }?.take(4000).orEmpty()
        } else ""
        return description + (if (snapshot == null) "" else "\nApplication: " + snapshot.packageName) +
            if (preview.isBlank()) "" else "\n\nVisible editor contents (local review only):\n" + preview +
                "\nReview recipients and current content in the app. Hidden fields and final outcomes are not verified by this preview."
    }
    fun canAutoNavigate(action: Action): Boolean {
        val proposal = pending ?: return false
        return state == State.AWAITING_CONFIRMATION && proposal.first == action &&
            proposal.second == screen.observe() && RoutinePolicy.allows(action,proposal.second)
    }
    fun approve(): State {
        if (state != State.AWAITING_CONFIRMATION) return state
        val (action, snapshot) = pending ?: run { state = State.BLOCKED; return state }
        pending = null
        when (RecoveryPolicy.decide(action,snapshot,screen.observe(),replans)) {
            RecoveryPolicy.Decision.REPLAN -> { replans++; state = State.RUNNING; return state }
            RecoveryPolicy.Decision.BLOCK -> { state = State.BLOCKED; return state }
            RecoveryPolicy.Decision.PROCEED -> Unit
        }
        if (action == Action.Finish || action is Action.Report) { state = State.COMPLETED; return state }
        if (action is Action.Wait) {
            waitedSeconds += action.seconds
            steps++
            state = State.VERIFYING
            return state
        }
        val ok = runCatching {
            when (action) {
                is Action.Open -> apps.open(action.name)
                is Action.Click -> snapshot?.let { screen.click(it, action.index) } == true
                is Action.LongPress -> snapshot?.let { screen.longPress(it,action.index) } == true
                is Action.SubmitEditor -> snapshot?.let { screen.submitEditor(it,action.index) } == true
                is Action.SelectAll -> snapshot?.let { screen.selectAll(it,action.index) } == true
                is Action.Type -> snapshot?.let { screen.type(it, action.index, action.text) } == true
                is Action.Scroll -> snapshot?.let { screen.scroll(it, action.index, action.forward) } == true
                is Action.Clipboard -> snapshot?.let { screen.clipboard(it,action.index,action.operation) } == true
                is Action.Swipe -> snapshot?.let { screen.swipe(it,action.direction) } == true
                Action.Back -> snapshot != null && screen.observe() == snapshot && screen.back()
                Action.Home -> snapshot != null && screen.observe() == snapshot && screen.home()
                Action.Finish, is Action.Report, is Action.Blocked, is Action.Wait -> false
            }
        }.getOrDefault(false)
        steps++
        state = if (ok) State.VERIFYING else State.BLOCKED
        return state
    }
    fun verified(success: Boolean): State {
        if (state == State.VERIFYING) state = if (success) State.RUNNING else State.BLOCKED
        return state
    }
}
