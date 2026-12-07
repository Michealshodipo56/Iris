package com.iris.assistant

/** Only grounded, snapshot-bound scrolling in recognized containers runs without approval. */
object RoutinePolicy {
    private val containers = setOf("ScrollView","HorizontalScrollView","RecyclerView","ListView","GridView","NestedScrollView")
    fun allows(action: TaskEngine.Action, snapshot: ScreenController.Snapshot?): Boolean {
        if (action !is TaskEngine.Action.Scroll || snapshot == null) return false
        val element = snapshot.elements.getOrNull(action.index) ?: return false
        return element.index == action.index && element.scrollable && !element.editable &&
            element.role.substringAfterLast('.') in containers &&
            if (action.forward) element.canScrollForward else element.canScrollBackward
    }
}
