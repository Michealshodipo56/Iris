package com.iris.assistant

object EditorPolicy {
    private fun field(snapshot: ScreenController.Snapshot,index: Int) =
        snapshot.elements.getOrNull(index)?.takeIf { it.index == index && it.editable && it.focused }
    fun canSubmit(snapshot: ScreenController.Snapshot,index: Int): Boolean =
        field(snapshot,index)?.canSubmit == true
    fun canSelectAll(snapshot: ScreenController.Snapshot,index: Int): Boolean =
        field(snapshot,index)?.canSelectAll == true
}
