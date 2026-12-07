package com.iris.assistant

/** Checks model proposals before presenting an approval; never dispatches actions. */
object ProposalPolicy {
    fun rejection(action: TaskEngine.Action, screen: ScreenController.Snapshot?): String? {
        if (action is TaskEngine.Action.Open || action is TaskEngine.Action.Blocked ||
            action is TaskEngine.Action.Report || action == TaskEngine.Action.Finish) return null
        if (screen == null) return "No usable screen observation"
        fun element(index: Int) = screen.elements.getOrNull(index)?.takeIf { it.index == index }
        val supported = when(action) {
            is TaskEngine.Action.Wait -> action.seconds in 1..30
            is TaskEngine.Action.Click -> ControlPolicy.clickIndex(screen,action.index) != null
            is TaskEngine.Action.LongPress -> element(action.index)?.longClickable == true
            is TaskEngine.Action.SubmitEditor -> EditorPolicy.canSubmit(screen,action.index)
            is TaskEngine.Action.SelectAll -> EditorPolicy.canSelectAll(screen,action.index)
            is TaskEngine.Action.Type -> element(action.index)?.editable == true
            is TaskEngine.Action.Scroll -> element(action.index)?.let {
                it.scrollable && if(action.forward) it.canScrollForward else it.canScrollBackward
            } == true
            is TaskEngine.Action.Clipboard -> element(action.index)?.let {
                when(action.operation) {
                    "copy" -> it.canCopy
                    "paste" -> it.editable && it.canPaste
                    else -> false
                }
            } == true
            is TaskEngine.Action.Swipe -> action.direction in setOf("up","down","left","right")
            else -> true
        }
        return if(supported) null else "Proposed control does not advertise the requested action"
    }
}
