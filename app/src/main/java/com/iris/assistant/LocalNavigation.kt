package com.iris.assistant

object LocalNavigation {
    fun scrollTarget(snapshot: ScreenController.Snapshot?,forward: Boolean): TaskEngine.Action.Scroll? {
        if(snapshot == null) return null
        return snapshot.elements.map { TaskEngine.Action.Scroll(it.index,forward) }
            .filter { RoutinePolicy.allows(it,snapshot) }.singleOrNull()
    }
    val help = """
        Available without an AI provider:
        Open / go to [app name] — launch an installed app
        Close / leave [app name] — return home if that app is visible (cannot force-stop it)
        Hey Iris, close — turn off the Iris companion and wake listening
        Show installed apps — list available apps
        What app is open — identify the current app
        Go home / Go back — navigate
        Scroll down / Scroll up — move one supported list
        Inspect screen — local control report
        Inspect file — choose a document
        Watch "Download complete" for 15 minutes — monitor an exact visible label
        Stop current task — cancel activity

        Connect an AI provider for compound tasks and screen-based reasoning.
    """.trimIndent()
}
