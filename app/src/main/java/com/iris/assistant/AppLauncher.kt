package com.iris.assistant

import android.content.Context
import android.content.Intent

class AppLauncher(private val context: Context) {
    data class App(val name: String, val packageName: String)
    fun installed(): List<App> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0).map {
            App(it.loadLabel(pm).toString(), it.activityInfo.packageName)
        }.distinct().sortedBy { it.name.lowercase() }
    }
    fun open(name: String): Boolean {
        val matches = installed().filter { it.name.equals(name.trim(), true) || it.packageName.equals(name.trim(), true) }.map { it.packageName }.distinct()
        val pkg = matches.singleOrNull() ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }
}
