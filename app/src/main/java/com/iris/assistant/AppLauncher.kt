package com.iris.assistant

import android.content.Context
import android.content.Intent

class AppLauncher(private val context: Context) : ApplicationControls {
    data class App(val name: String, val packageName: String)
    fun installed(): List<App> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0).map {
            App(it.loadLabel(pm).toString(), it.activityInfo.packageName)
        }.distinct().sortedBy { it.name.lowercase() }
    }
    fun resolve(name: String): String? {
        val matches = installed().filter { it.name.equals(name.trim(), true) || it.packageName.equals(name.trim(), true) }.map { it.packageName }.distinct()
        return matches.singleOrNull()
    }
    override fun open(name: String): Boolean {
        val lock = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        val power = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        if (lock.isKeyguardLocked || !power.isInteractive) return false
        val pkg = resolve(name) ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }
}
