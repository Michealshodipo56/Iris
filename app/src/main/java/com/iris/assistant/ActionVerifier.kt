package com.iris.assistant

object ActionVerifier {
    enum class Result { VERIFIED, UNKNOWN }
    private fun sameControl(old: ScreenController.Element, current: ScreenController.Element): Boolean =
        old.index == current.index && old.role == current.role && old.resourceId == current.resourceId && old.bounds == current.bounds
    fun verify(action: TaskEngine.Action, before: ScreenController.Snapshot?, after: ScreenController.Snapshot?, expectedPackage: String? = null, scrollEvidence: Boolean = false): Result {
        if (after == null) return Result.UNKNOWN
        return when (action) {
            is TaskEngine.Action.Open -> if (expectedPackage != null && after.packageName == expectedPackage) Result.VERIFIED else Result.UNKNOWN
            is TaskEngine.Action.Click -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    RoutinePolicy.allows(action,before) && old != null && current != null &&
                    sameControl(old,current) && current.editable && current.focused &&
                    old.textDigest == current.textDigest) Result.VERIFIED else Result.UNKNOWN
            }
            is TaskEngine.Action.Type -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    old?.editable == true && current?.editable == true && sameControl(old,current) &&
                    old.textDigest != null && old.textDigest != current.textDigest && current.textDigest == ScreenController.digest(action.text))
                    Result.VERIFIED else Result.UNKNOWN
            }
            is TaskEngine.Action.SelectAll -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    old != null && current != null && old.editable && current.editable && current.focused &&
                    sameControl(old,current) && old.textDigest != null && old.textDigest == current.textDigest &&
                    current.textLength > 0 && current.selectionStart == 0 && current.selectionEnd == current.textLength)
                    Result.VERIFIED else Result.UNKNOWN
            }
            is TaskEngine.Action.Scroll -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    scrollEvidence && old != null && current != null && sameControl(old,current) &&
                    RoutinePolicy.allows(action,before) && current.scrollable &&
                    before.elements.filterNot { it.editable }.map { it.label } != after.elements.filterNot { it.editable }.map { it.label })
                    Result.VERIFIED else Result.UNKNOWN
            }
            // A changed screen alone does not prove that a click or navigation achieved its goal.
            else -> Result.UNKNOWN
        }
    }
}
