package com.iris.assistant

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo as Node

/** In-memory observations only. Never include password fields. */
class ScreenController(private val service: AccessibilityService) : DeviceControls {
    data class Element(val index: Int, val role: String, val label: String, val clickable: Boolean, val editable: Boolean, val scrollable: Boolean, val canCopy: Boolean = false, val canPaste: Boolean = false, val canScrollForward: Boolean = false, val canScrollBackward: Boolean = false, val textDigest: String? = null, val clickTarget: Int? = null, val resourceId: String = "", val bounds: String = "", val longClickable: Boolean = false, val focused: Boolean = false, val canSubmit: Boolean = false, val canSelectAll: Boolean = false, val textLength: Int = -1, val selectionStart: Int = -1, val selectionEnd: Int = -1)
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
        var enqueued = 1
        while (queue.isNotEmpty() && visited++ < 1500) {
            val n = queue.removeFirst()
            if (n.isPassword) continue
            if (n.isVisibleToUser && n.isEnabled) result.add(n)
            for (i in 0 until minOf(n.childCount,1500-enqueued)) n.getChild(i)?.let { queue.add(it); enqueued++ }
        }
        return result
    }
    companion object {
        fun digest(text: String): String = java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    private fun rect(n: Node) = android.graphics.Rect().also { n.getBoundsInScreen(it) }
    private fun clickTarget(n: Node, index: Int, all: List<Node>): Int? {
        if (n.isClickable) return index
        if (n.isEditable || (n.contentDescription ?: n.text).isNullOrBlank()) return null
        val child = rect(n)
        if (child.isEmpty) return null
        var parent = n.parent
        repeat(5) {
            val candidate = parent ?: return null
            if (candidate.isPassword || candidate.isEditable || !candidate.isEnabled || !candidate.isVisibleToUser) return null
            if (candidate.isClickable) {
                val outer = rect(candidate)
                val target = all.indexOf(candidate)
                return target.takeIf {
                    it >= 0 && outer.contains(child) && outer.width() <= child.width()*3L &&
                        outer.height() <= child.height()*3L
                }
            }
            parent = candidate.parent
        }
        return null
    }
    private fun describe(n: Node, i: Int, all: List<Node>) = Element(i, n.className?.toString().orEmpty(),
        (n.contentDescription ?: n.text ?: "").toString().take(500), n.isClickable, n.isEditable, n.isScrollable, n.actionList.any { it.id == Node.ACTION_COPY }, n.isEditable && n.actionList.any { it.id == Node.ACTION_PASTE }, n.actionList.any { it.id == Node.ACTION_SCROLL_FORWARD }, n.actionList.any { it.id == Node.ACTION_SCROLL_BACKWARD }, if (n.isEditable) digest(n.text?.toString().orEmpty()) else null,
        clickTarget(n,i,all),n.viewIdResourceName.orEmpty().take(200),rect(n).flattenToString(),n.isLongClickable,n.isFocused,canSubmit(n),n.isEditable && n.actionList.any { it.id == Node.ACTION_SET_SELECTION },
        if(n.isEditable) n.text?.length ?: -1 else -1, if(n.isEditable) n.textSelectionStart else -1, if(n.isEditable) n.textSelectionEnd else -1)
    private fun foregroundRoot(): Node? {
        val windows = service.windows
        if (windows.isEmpty()) {
            val root = service.rootInActiveWindow ?: return null
            return root.takeIf { it.window?.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION &&
                it.packageName?.toString() !in setOf(service.packageName,"com.android.systemui") }
        }
        // Unknown focused surfaces can be secure dialogs. Never fall through to an older app behind them.
        if (windows.any { (it.isActive || it.isFocused) && it.root == null }) return null
        val roots = windows.mapNotNull { window -> window.root?.let { window to it } }
        val descriptors = roots.map { (window,root) ->
            val pkg = root.packageName?.toString().orEmpty()
            val kind = when (window.type) {
                android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION -> ForegroundWindowPolicy.Kind.APPLICATION
                android.view.accessibility.AccessibilityWindowInfo.TYPE_INPUT_METHOD -> ForegroundWindowPolicy.Kind.INPUT_METHOD
                android.view.accessibility.AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY ->
                    if (pkg == service.packageName) ForegroundWindowPolicy.Kind.IRIS_OVERLAY else ForegroundWindowPolicy.Kind.OTHER
                else -> ForegroundWindowPolicy.Kind.OTHER
            }
            ForegroundWindowPolicy.Window(window.id,pkg,kind,window.layer,window.isActive,window.isFocused)
        }
        val id = ForegroundWindowPolicy.select(descriptors,service.packageName) ?: return null
        return roots.singleOrNull { it.first.id == id }?.second
    }
    override fun observe(): Snapshot? {
        if (!available()) return null
        val root = foregroundRoot() ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (pkg == service.packageName || pkg == "com.android.systemui") return null
        return Snapshot(pkg, root.windowId, nodes(root).let { all -> all.mapIndexed { i,n -> describe(n,i,all) } })
    }
    private fun target(snapshot: Snapshot, index: Int): Node? {
        if (!available()) return null
        val root = foregroundRoot() ?: return null
        if (root.packageName?.toString() != snapshot.packageName || root.windowId != snapshot.windowId) return null
        val current = nodes(root)
        if (current.mapIndexed { i,n -> describe(n,i,current) } != snapshot.elements) return null
        return current.getOrNull(index)
    }
    override fun click(snapshot: Snapshot, index: Int): Boolean {
        val resolved = ControlPolicy.clickIndex(snapshot,index) ?: return false
        return target(snapshot,resolved)?.takeIf { it.isClickable }?.performAction(Node.ACTION_CLICK) == true
    }
    private fun canSubmit(n: Node): Boolean =
        android.os.Build.VERSION.SDK_INT >= 30 && n.isEditable && n.isFocused && !n.isPassword &&
            n.actionList.any { it.id == Node.AccessibilityAction.ACTION_IME_ENTER.id }
    override fun submitEditor(snapshot: Snapshot, index: Int): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 30 || !EditorPolicy.canSubmit(snapshot,index)) return false
        val node = target(snapshot,index)?.takeIf { canSubmit(it) } ?: return false
        return node.performAction(Node.AccessibilityAction.ACTION_IME_ENTER.id)
    }
    override fun selectAll(snapshot: Snapshot,index: Int): Boolean {
        if (!EditorPolicy.canSelectAll(snapshot,index)) return false
        val node = target(snapshot,index)?.takeIf { it.isEditable && it.isFocused && !it.isPassword } ?: return false
        val length = node.text?.length ?: return false
        if (length <= 0 || length > 10000 || node.actionList.none { it.id == Node.ACTION_SET_SELECTION }) return false
        return node.performAction(Node.ACTION_SET_SELECTION,Bundle().apply {
            putInt(Node.ACTION_ARGUMENT_SELECTION_START_INT,0)
            putInt(Node.ACTION_ARGUMENT_SELECTION_END_INT,length)
        })
    }
    override fun longPress(snapshot: Snapshot, index: Int): Boolean =
        target(snapshot,index)?.takeIf { it.isLongClickable && !it.isPassword }?.performAction(Node.ACTION_LONG_CLICK) == true
    override fun type(snapshot: Snapshot, index: Int, text: String): Boolean {
        val n = target(snapshot,index)?.takeIf { it.isEditable && !it.isPassword } ?: return false
        if (text.length > 10000) return false
        return n.performAction(Node.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text)
        })
    }
    override fun scroll(snapshot: Snapshot, index: Int, forward: Boolean): Boolean =
        target(snapshot,index)?.takeIf { it.isScrollable }?.performAction(
            if (forward) Node.ACTION_SCROLL_FORWARD else Node.ACTION_SCROLL_BACKWARD) == true
    override fun clipboard(snapshot: Snapshot, index: Int, operation: String): Boolean {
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
    override fun swipe(snapshot: Snapshot, direction: String): Boolean {
        if (observe() != snapshot) return false
        val root = foregroundRoot() ?: return false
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
    override fun back(): Boolean = available() && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    override fun home(): Boolean = available() && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
}
