package com.iris.assistant

/** Replan only before dispatch; never retry an uncertain side effect. */
object RecoveryPolicy {
    const val MAX_REPLANS = 3
    enum class Decision { PROCEED, REPLAN, BLOCK }
    fun decide(action: TaskEngine.Action, expected: ScreenController.Snapshot?, actual: ScreenController.Snapshot?, replans: Int): Decision {
        // A written answer has no Android side effect and does not depend on a window.
        if (action is TaskEngine.Action.Open || action is TaskEngine.Action.Report) return Decision.PROCEED
        if (expected == null || actual == null || expected.packageName != actual.packageName)
            return Decision.BLOCK
        if (expected == actual) return Decision.PROCEED
        return if (replans < MAX_REPLANS) Decision.REPLAN else Decision.BLOCK
    }
}
