package com.iris.assistant

/** Session-only progress; never stores typed strings, screen labels or clipboard contents. */
class TaskJournal {
    private data class Visit(val action: String, val screenKey: String)
    private val visits = ArrayDeque<Visit>()
    private val outcomes = ArrayDeque<String>()
    var verifiedCount = 0
        private set
    fun reset() { visits.clear(); outcomes.clear(); verifiedCount = 0 }
    fun describe(action: TaskEngine.Action): String = when (action) {
        is TaskEngine.Action.Open -> "open application"
        is TaskEngine.Action.Wait -> "wait " + action.seconds + " seconds"
        is TaskEngine.Action.Click -> "click control #${action.index}"
        is TaskEngine.Action.LongPress -> "long press control #${action.index}"
        is TaskEngine.Action.SubmitEditor -> "submit editor #${action.index}"
        is TaskEngine.Action.SelectAll -> "select text in control #${action.index}"
        is TaskEngine.Action.Type -> "enter text in control #${action.index}"
        is TaskEngine.Action.Scroll -> (if (action.forward) "scroll forward" else "scroll backward") + " in control #${action.index}"
        is TaskEngine.Action.Clipboard -> action.operation + " in control #${action.index}"
        is TaskEngine.Action.Swipe -> "swipe " + action.direction
        TaskEngine.Action.Back -> "back"
        TaskEngine.Action.Home -> "home"
        is TaskEngine.Action.Report -> "report"
        is TaskEngine.Action.Blocked -> "blocked"
        TaskEngine.Action.Finish -> "finish"
    }
    fun record(action: TaskEngine.Action, snapshot: ScreenController.Snapshot?): Boolean {
        val signature = ScreenController.digest(action.toString())
        val key = ScreenController.digest(snapshot.toString())
        val visit = Visit(signature,key)
        if (visits.count { it == visit } >= 2) return false
        visits.addLast(visit)
        if (visits.size > 40) visits.removeFirst()
        return true
    }
    fun outcome(action: TaskEngine.Action, verified: Boolean) {
        if (verified) verifiedCount++
        outcomes.addLast(describe(action) + if (verified) ": verified" else ": not verified")
        if (outcomes.size > 12) outcomes.removeFirst()
    }
    fun context(): String = outcomes.joinToString("; ")
}
