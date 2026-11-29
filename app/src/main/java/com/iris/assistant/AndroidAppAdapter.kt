package com.iris.assistant
import android.content.Context
import android.content.Intent

class AndroidAppAdapter(private val context: Context): DeviceAdapter {
    override fun supports(action: DeviceAction) = action is DeviceAction.OpenApp
    override fun execute(action: DeviceAction): ActionResult {
        if (action !is DeviceAction.OpenApp) return ActionResult.Failed("Unsupported action")
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(action.packageName)
                ?: return ActionResult.Failed("App unavailable or not visible")
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ActionResult.Completed
        } catch (_: Exception) { ActionResult.Failed("Unable to launch app") }
    }
}
