package com.iris.assistant

/** Local event metadata only; no event text or node content retained. */
object ScrollEvidence {
    data class Expected(val pkg: String, val window: Int, val role: String, val resourceId: String,
        val bounds: String, val forward: Boolean, val start: Long)
    data class Event(val pkg: String, val window: Int, val role: String, val resourceId: String,
        val bounds: String, val time: Long, val dx: Int, val dy: Int)
    fun expected(action: TaskEngine.Action, snapshot: ScreenController.Snapshot?, start: Long): Expected? {
        if (action !is TaskEngine.Action.Scroll || snapshot == null || !RoutinePolicy.allows(action,snapshot)) return null
        val node = snapshot.elements.getOrNull(action.index) ?: return null
        if (node.bounds.isBlank()) return null
        return Expected(snapshot.packageName,snapshot.windowId,node.role,node.resourceId,node.bounds,action.forward,start)
    }
    fun matches(expected: Expected, event: Event): Boolean {
        if (event.pkg != expected.pkg || event.window != expected.window || event.role != expected.role ||
            event.resourceId != expected.resourceId || event.bounds != expected.bounds ||
            event.time < expected.start || event.time - expected.start > 4000L) return false
        if (event.dx == -1 || event.dy == -1) return false
        // A negative delta means reverse motion. Missing or mixed direction is inconclusive.
        return if (expected.forward) (event.dx > 0 || event.dy > 0) && event.dx >= 0 && event.dy >= 0
            else (event.dx < 0 || event.dy < 0) && event.dx <= 0 && event.dy <= 0
    }
}
