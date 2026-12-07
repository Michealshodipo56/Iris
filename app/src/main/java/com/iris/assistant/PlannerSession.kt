package com.iris.assistant

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** Main-thread coordinator; network planning runs off the UI thread. */
class PlannerSession(private val engine: TaskEngine, private val planner: Planner,
    private val onProposal: (TaskEngine.Action, TaskEngine.State) -> Unit,
    private val onError: (String) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var generation = 0L
    private var busy = false
    private var rejectedProposals = 0
    private val journal = TaskJournal()
    private val memory = ConversationMemory()
    private var memoryEnabled = true
    private var currentAction: TaskEngine.Action? = null
    private var taskResult: String? = null
    fun clearMemory() = memory.clear()
    fun setMemoryEnabled(enabled: Boolean) { memoryEnabled = enabled; if (!enabled) memory.clear() }
    fun progress(): String = "Task: " + engine.state.name + "\nVerified actions: " + journal.verifiedCount + " (limit: 40 attempts)\n" + journal.context() + (taskResult?.let { "\n\nAI result:\n" + it } ?: "")
    private var routine = false
    private var timeout: Runnable? = null
    @Volatile private var closed = false
    fun start(goal: String, image: String? = null, expected: ScreenController.Snapshot? = null, routineNavigation: Boolean = false) {
        check(!closed)
        cancel()
        journal.reset()
        rejectedProposals = 0
        currentAction = null
        engine.start(goal)
        routine = routineNavigation
        if (image != null && engine.observe() != expected) { engine.cancel(); onError("Screen changed before visual planning"); return }
        val token = generation
        timeout = Runnable {
            if (isCurrent(token) && engine.state in setOf(TaskEngine.State.RUNNING,TaskEngine.State.AWAITING_CONFIRMATION,TaskEngine.State.VERIFYING)) {
                cancel(); onError("AI task timed out")
            }
        }.also { main.postDelayed(it,600000L) }
        request("Task started",image)
    }
    fun request(previous: String, image: String? = null) {
        if (closed || busy || engine.state != TaskEngine.State.RUNNING) return
        val token = generation
        val snapshot = engine.observe()
        val goal = engine.currentGoal()
        val context = "Previous conversation (session only):\n" + (if (memoryEnabled) memory.context() else "disabled") +
            "\nCurrent task feedback: " + previous + "\nVerified action history (no screen content): " + journal.context()
        busy = true
        worker.execute {
            if (closed || token != generation) return@execute
            val operation: suspend () -> TaskEngine.Action = {
                if (image != null && planner is RemotePlanner) planner.nextVisual(goal,snapshot,context,image)
                else planner.next(goal,snapshot,context)
            }
            operation.startCoroutine(object : Continuation<TaskEngine.Action> {
                override val context = EmptyCoroutineContext
                override fun resumeWith(result: Result<TaskEngine.Action>) {
                    main.post {
                        if (closed || token != generation) return@post
                        busy = false
                        result.fold({ action ->
                            val rejection = ProposalPolicy.rejection(action,snapshot)
                            if (rejection != null) {
                                rejectedProposals++
                                if (rejectedProposals >= 3) {
                                    engine.cancel()
                                    onError("AI task blocked: unsupported proposals")
                                } else {
                                    request("Previous proposal rejected before dispatch: " + rejection + ". Nothing executed. Choose a supported action or report a blocker.")
                                }
                            } else if (!journal.record(action,snapshot)) {
                                engine.cancel()
                                onError("AI task blocked: repeated action on unchanged screen")
                            } else {
                                currentAction = action
                                val state = engine.propose(action,snapshot)
                                if (action is TaskEngine.Action.Blocked && state == TaskEngine.State.BLOCKED) {
                                    taskResult = action.reason
                                    currentAction = null
                                }
                                onProposal(action,state)
                            }
                        }, {
                            engine.cancel()
                            onError(PlannerFailure.describe(it))
                        })
                    }
                }
            })
        }
    }
    fun isActive(): Boolean = engine.state in setOf(TaskEngine.State.RUNNING,TaskEngine.State.AWAITING_CONFIRMATION,TaskEngine.State.VERIFYING)
    fun token(): Long = generation
    fun isCurrent(token: Long): Boolean = !closed && generation == token
    fun approvalDescription(action: TaskEngine.Action): String = engine.approvalDescription(action)
    fun canAutoNavigate(action: TaskEngine.Action): Boolean = engine.canAutoNavigate(action)
    fun approve(): TaskEngine.State {
        val state = engine.approve()
        if (state == TaskEngine.State.COMPLETED && currentAction is TaskEngine.Action.Report) {
            taskResult = (currentAction as TaskEngine.Action.Report).message
            if (memoryEnabled) memory.remember(engine.currentGoal(), taskResult.orEmpty())
        }
        if (state == TaskEngine.State.COMPLETED || state == TaskEngine.State.BLOCKED) {
            if (state == TaskEngine.State.BLOCKED) currentAction?.let { journal.outcome(it,false) }
            currentAction = null
        }
        return state
    }
    fun replanUnexecutedAction() {
        if (engine.state != TaskEngine.State.RUNNING || busy) return
        currentAction = null
        request("Screen changed before dispatch. Previous proposed action was NOT executed. Plan from the new observation.")
    }
    fun verify(success: Boolean) {
        if (engine.state != TaskEngine.State.VERIFYING) return
        val wasWait = currentAction is TaskEngine.Action.Wait
        currentAction?.let { journal.outcome(it,success) }
        currentAction = null
        if (engine.verified(success) == TaskEngine.State.RUNNING) request(if(wasWait) "Wait elapsed; inspect current screen. Task outcome is not established." else "Previous action verified")
        else if (engine.state == TaskEngine.State.BLOCKED) onError("Action verification failed")
    }
    fun cancel() { generation++; (planner as? CancellablePlanner)?.cancelPending(); busy = false; routine = false; currentAction = null; taskResult = null; timeout?.let { main.removeCallbacks(it) }; timeout = null; engine.cancel() }
    fun close() { cancel(); memory.clear(); closed = true; worker.shutdownNow() }
}
