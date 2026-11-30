package com.iris.assistant

object ActionVerifier {
    enum class Result { VERIFIED, UNKNOWN }
    fun verify(action: TaskEngine.Action, before: ScreenController.Snapshot?, after: ScreenController.Snapshot?, expectedPackage: String? = null): Result {
        if (after == null) return Result.UNKNOWN
        return when (action) {
            is TaskEngine.Action.Open -> if (expectedPackage != null && after.packageName == expectedPackage) Result.VERIFIED else Result.UNKNOWN
            is TaskEngine.Action.Type -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    old?.editable == true && current?.editable == true && old.role == current.role &&
                    old.textDigest != null && old.textDigest != current.textDigest && current.textDigest == ScreenController.digest(action.text))
                    Result.VERIFIED else Result.UNKNOWN
            }
            is TaskEngine.Action.Scroll -> {
                val old = before?.elements?.getOrNull(action.index)
                val current = after.elements.getOrNull(action.index)
                if (before != null && before.packageName == after.packageName && before.windowId == after.windowId &&
                    old != null && current != null && old.role == current.role &&
                    RoutinePolicy.allows(action,before) && current.scrollable &&
                    before.elements.filterNot { it.editable }.map { it.label } != after.elements.filterNot { it.editable }.map { it.label })
                    Result.VERIFIED else Result.UNKNOWN
            }
            // A changed screen alone does not prove that a click or navigation achieved its goal.
            else -> Result.UNKNOWN
        }
    }
}
