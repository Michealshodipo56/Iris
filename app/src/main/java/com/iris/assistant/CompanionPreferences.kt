package com.iris.assistant

import android.content.Context

/** Non-sensitive user preferences only. Never stores task text or credentials. */
class CompanionPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("iris_companion",Context.MODE_PRIVATE)
    var sizeDp: Int
        get() = prefs.getInt("size_dp",72).coerceIn(56,88)
        set(value) { prefs.edit().putInt("size_dp",value.coerceIn(56,88)).apply() }
    var animate: Boolean
        get() = prefs.getBoolean("animate",true)
        set(value) { prefs.edit().putBoolean("animate",value).apply() }
    var bellEnabled: Boolean
        get() = prefs.getBoolean("bell_enabled",true)
        set(value) { prefs.edit().putBoolean("bell_enabled",value).apply() }
    fun position() = CompanionPlacement.Position(
        prefs.getFloat("position_x",0.96f),prefs.getFloat("position_y",0.28f))
    fun savePosition(position: CompanionPlacement.Position) {
        prefs.edit().putFloat("position_x",position.x).putFloat("position_y",position.y).apply()
    }
    fun resetPosition() { prefs.edit().remove("position_x").remove("position_y").apply() }
}
