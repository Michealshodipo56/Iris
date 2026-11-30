package com.iris.assistant

object ControlPolicy {
    fun clickIndex(snapshot: ScreenController.Snapshot, index: Int): Int? {
        val element = snapshot.elements.getOrNull(index) ?: return null
        if (element.index != index) return null
        if (element.clickable) return index
        if (element.editable || element.label.isBlank()) return null
        val destination = element.clickTarget ?: return null
        val target = snapshot.elements.getOrNull(destination) ?: return null
        return destination.takeIf { target.index == it && target.clickable && !target.editable }
    }
}
