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
    @Volatile private var closed = false
    fun start(goal: String, image: String? = null, expected: ScreenController.Snapshot? = null) {
        check(!closed)
        cancel()
        engine.start(goal)
        if (image != null && engine.observe() != expected) { engine.cancel(); onError("Screen changed before visual planning"); return }
        request("Task started",image)
    }
    fun request(previous: String, image: String? = null) {
        if (closed || busy || engine.state != TaskEngine.State.RUNNING) return
        val token = generation
        val snapshot = engine.observe()
        val goal = engine.currentGoal()
        busy = true
        worker.execute {
            if (closed || token != generation) return@execute
            val operation: suspend () -> TaskEngine.Action = {
                if (image != null && planner is RemotePlanner) planner.nextVisual(goal,snapshot,previous,image)
                else planner.next(goal,snapshot,previous)
            }
            operation.startCoroutine(object : Continuation<TaskEngine.Action> {
                override val context = EmptyCoroutineContext
                override fun resumeWith(result: Result<TaskEngine.Action>) {
                    main.post {
                        if (closed || token != generation) return@post
                        busy = false
                        result.fold({ action ->
                            onProposal(action, engine.propose(action, snapshot))
                        }, {
                            engine.cancel()
                            onError("Planner request failed")
                        })
                    }
                }
            })
        }
    }
    fun token(): Long = generation
    fun isCurrent(token: Long): Boolean = !closed && generation == token
    fun approve(): TaskEngine.State = engine.approve()
    fun verify(success: Boolean) {
        if (engine.verified(success) == TaskEngine.State.RUNNING) request("Previous action verified")
        else if (engine.state == TaskEngine.State.BLOCKED) onError("Action verification failed")
    }
    fun cancel() { generation++; busy = false; engine.cancel() }
    fun close() { cancel(); closed = true; worker.shutdownNow() }
}
