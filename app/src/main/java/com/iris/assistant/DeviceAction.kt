package com.iris.assistant

/** Future adapters implement explicit capabilities rather than unrestricted shell execution. */
sealed interface DeviceAction {
    data class OpenApp(val packageName: String): DeviceAction
    data class ComposeText(val packageName: String, val text: String): DeviceAction
    data class TerminalCommand(val executable: String, val arguments: List<String>): DeviceAction
}
sealed interface ActionResult {
    data object Completed: ActionResult
    data class NeedsApproval(val reason: String): ActionResult
    data class Failed(val reason: String): ActionResult
}
interface DeviceAdapter {
    fun supports(action: DeviceAction): Boolean
    fun execute(action: DeviceAction): ActionResult
}
