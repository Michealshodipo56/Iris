package com.iris.assistant

/** Selects one foreground application, never a keyboard, permission surface or arbitrary background app. */
object ForegroundWindowPolicy {
    enum class Kind { APPLICATION, INPUT_METHOD, IRIS_OVERLAY, OTHER }
    data class Window(val id: Int, val packageName: String, val kind: Kind,
        val layer: Int, val active: Boolean, val focused: Boolean)

    fun select(windows: List<Window>, irisPackage: String): Int? {
        val engaged = windows.filter { it.active || it.focused }
        if (engaged.any { it.kind == Kind.OTHER ||
            it.kind == Kind.APPLICATION && (it.packageName == irisPackage || it.packageName == "com.android.systemui") }) return null
        val apps = windows.filter { it.kind == Kind.APPLICATION &&
            it.packageName.isNotBlank() && it.packageName != irisPackage && it.packageName != "com.android.systemui" }
        val foreground = apps.filter { it.active || it.focused }.distinctBy { it.id }
        if (foreground.size == 1) return foreground.single().id
        if (foreground.isNotEmpty()) return null
        // A focusable Iris panel or IME can cover the single application. Split-screen is ambiguous.
        if (engaged.isEmpty() || engaged.any { it.kind !in setOf(Kind.IRIS_OVERLAY,Kind.INPUT_METHOD) }) return null
        return apps.distinctBy { it.id }.singleOrNull()?.id
    }
}
