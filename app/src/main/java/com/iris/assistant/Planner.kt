package com.iris.assistant

import org.json.JSONObject

interface Planner {
    suspend fun next(goal: String, screen: ScreenController.Snapshot?, previousResult: String): TaskEngine.Action
}

/** Optional transport cancellation in addition to the session's stale-result fence. */
interface CancellablePlanner { fun cancelPending() }

object ActionDecoder {
    fun decode(raw: String): TaskEngine.Action {
        require(raw.length <= 16000)
        val json = JSONObject(raw)
        fun index(): Int {
            val value = json.get("index")
            require(value is Int && value in 0..1499)
            return value
        }
        fun string(key: String, max: Int): String {
            val value = json.get(key)
            require(value is String && value.isNotBlank() && value.length <= max)
            return value
        }
        return when (json.getString("action")) {
            "open" -> TaskEngine.Action.Open(string("name", 200))
            "wait" -> {
                val seconds = json.get("seconds")
                require(seconds is Int && seconds in 1..30)
                TaskEngine.Action.Wait(seconds)
            }
            "click" -> TaskEngine.Action.Click(index())
            "long_press" -> TaskEngine.Action.LongPress(index())
            "submit_editor" -> TaskEngine.Action.SubmitEditor(index())
            "select_all" -> TaskEngine.Action.SelectAll(index())
            "type" -> TaskEngine.Action.Type(index(), string("text", 10000))
            "scroll" -> TaskEngine.Action.Scroll(index(), json.get("forward") as Boolean)
            "copy", "paste" -> TaskEngine.Action.Clipboard(index(),json.getString("action"))
            "swipe" -> TaskEngine.Action.Swipe(string("direction", 5).also { require(it in setOf("up","down","left","right")) })
            "back" -> TaskEngine.Action.Back
            "home" -> TaskEngine.Action.Home
            "report" -> TaskEngine.Action.Report(string("message",4000))
            "blocked" -> TaskEngine.Action.Blocked(string("reason",1000))
            "finish" -> TaskEngine.Action.Finish
            else -> throw IllegalArgumentException("Unsupported action")
        }
    }
}
