package com.iris.assistant

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo as Node

/** In-memory observations only. Never include password fields. */
class ScreenController(private val service: AccessibilityService) {
    data class Element(val index: Int, val role: String, val label: String, val clickable: Boolean, val editable: Boolean, val scrollable: Boolean, val canCopy: Boolean = false, val canPaste: Boolean = false, val canScrollForward: Boolean = false, val canScrollBackward: Boolean = false, val textDigest: String? = null)
    data class Snapshot(val packageName: String, val windowId: Int, val elements: List<Element>)
    private fun available(): Boolean {
        val lock = service.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val power = service.getSystemService(Context.POWER_SERVICE) as PowerManager
        return !lock.isKeyguardLocked && power.isInteractive
    }
    private fun nodes(root: Node): List<Node> {
        val queue = java.util.ArrayDeque<Node>()
        val result = mutableListOf<Node>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited++ < 1500) {
            val n = queue.removeFirst()
            if (n.isPassword) continue
            if (n.isVisibleToUser && n.isEnabled) result.add(n)
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.add(it) }
        }
        return result
    }
    companion object {
        fun digest(text: String): String = java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    private fun describe(n: Node, i: Int) = Element(i, n.className?.toString().orEmpty(),
        (n.contentDescription ?: n.text ?: "").toString().take(500), n.isClickable, n.isEditable, n.isScrollable, n.actionList.any { it.id == Node.ACTION_COPY }, n.isEditable && n.actionList.any { it.id == Node.ACTION_PASTE }, n.actionList.any { it.id == Node.ACTION_SCROLL_FORWARD }, n.actionList.any { it.id == Node.ACTION_SCROLL_BACKWARD }, if (n.isEditable) digest(n.text?.toString().orEmpty()) else null)
    fun observe(): Snapshot? {
        if (!available()) return null
        val root = service.rootInActiveWindow ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (pkg == service.packageName || pkg == "com.android.systemui") return null
        return Snapshot(pkg, root.windowId, nodes(root).mapIndexed { i,n -> describe(n,i) })
    }
    private fun target(snapshot: Snapshot, index: Int): Node? {
        if (!available()) return null
        val root = service.rootInActiveWindow ?: return null
        if (root.packageName?.toString() != snapshot.packageName || root.windowId != snapshot.windowId) return null
        val current = nodes(root)
        if (current.mapIndexed { i,n -> describe(n,i) } != snapshot.elements) return null
        return current.getOrNull(index)
    }
    fun click(snapshot: Snapshot, index: Int): Boolean =
        target(snapshot,index)?.takeIf { it.isClickable }?.performAction(Node.ACTION_CLICK) == true
    fun type(snapshot: Snapshot, index: Int, text: String): Boolean {
        val n = target(snapshot,index)?.takeIf { it.isEditable && !it.isPassword } ?: return false
        if (text.length > 10000) return false
        return n.performAction(Node.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text)
        })
    }
    fun scroll(snapshot: Snapshot, index: Int, forward: Boolean): Boolean =
        target(snapshot,index)?.takeIf { it.isScrollable }?.performAction(
            if (forward) Node.ACTION_SCROLL_FORWARD else Node.ACTION_SCROLL_BACKWARD) == true
    fun clipboard(snapshot: Snapshot, index: Int, operation: String): Boolean {
        val node = target(snapshot,index) ?: return false
        if (node.isPassword) return false
        val action = when (operation) {
            "copy" -> Node.ACTION_COPY
            "paste" -> if (node.isEditable) Node.ACTION_PASTE else return false
            else -> return false
        }
        if (node.actionList.none { it.id == action }) return false
        return node.performAction(action)
    }
    fun swipe(snapshot: Snapshot, direction: String): Boolean {
        if (observe() != snapshot) return false
        val root = service.rootInActiveWindow ?: return false
        val bounds = android.graphics.Rect().also { root.getBoundsInScreen(it) }
        if (bounds.width() < 100 || bounds.height() < 100) return false
        val x = bounds.exactCenterX()
        val y = bounds.exactCenterY()
        val dx = bounds.width() * 0.25f
        val dy = bounds.height() * 0.25f
        val path = android.graphics.Path()
        when (direction) {
            "up" -> { path.moveTo(x,y+dy); path.lineTo(x,y-dy) }
            "down" -> { path.moveTo(x,y-dy); path.lineTo(x,y+dy) }
            "left" -> { path.moveTo(x+dx,y); path.lineTo(x-dx,y) }
            "right" -> { path.moveTo(x-dx,y); path.lineTo(x+dx,y) }
            else -> return false
        }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path,0,400)).build()
        return service.dispatchGesture(gesture,null,null)
    }
    fun back(): Boolean = available() && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    fun home(): Boolean = available() && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
}
