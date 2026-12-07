package com.iris.assistant

/** Only grounded, snapshot-bound scrolling or focusing an editable field runs without approval. */
object RoutinePolicy {
    private val containers = setOf("ScrollView","HorizontalScrollView","RecyclerView","ListView","GridView","NestedScrollView")
    fun allows(action: TaskEngine.Action, snapshot: ScreenController.Snapshot?): Boolean {
        if (snapshot == null) return false
        if (action is TaskEngine.Action.Click) {
            val field = snapshot.elements.getOrNull(action.index) ?: return false
            return field.index == action.index && field.editable && field.clickable && !field.focused &&
                ControlPolicy.clickIndex(snapshot,action.index) == action.index
        }
        if (action !is TaskEngine.Action.Scroll) return false
        val element = snapshot.elements.getOrNull(action.index) ?: return false
        return element.index == action.index && element.scrollable && !element.editable &&
            element.role.substringAfterLast('.') in containers &&
            if (action.forward) element.canScrollForward else element.canScrollBackward
    }
}
