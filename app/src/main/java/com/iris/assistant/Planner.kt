package com.iris.assistant

import org.json.JSONObject
import android.util.JsonReader
import android.util.JsonToken
import java.io.StringReader

interface Planner {
    suspend fun next(goal: String, screen: ScreenController.Snapshot?, previousResult: String): TaskEngine.Action
}

/** Optional transport cancellation in addition to the session's stale-result fence. */
interface CancellablePlanner { fun cancelPending() }

object ActionDecoder {
    fun decode(raw: String): TaskEngine.Action {
        require(raw.length <= 16000)
        val lines=raw.trim().lines()
        val source=if (lines.firstOrNull()?.lowercase() in setOf("```json","```")) {
            require(lines.size >= 3 && lines.last() == "```")
            lines.drop(1).dropLast(1).joinToString("\n")
        } else raw.trim()
        val json=JSONObject()
        val keys=mutableSetOf<String>()
        JsonReader(StringReader(source)).use { reader ->
            reader.isLenient=false
            reader.beginObject()
            while (reader.hasNext()) {
                val key=reader.nextName()
                require(keys.add(key)) { "Duplicate action field" }
                val value: Any=when(reader.peek()) {
                    JsonToken.STRING -> reader.nextString()
                    JsonToken.BOOLEAN -> reader.nextBoolean()
                    JsonToken.NUMBER -> reader.nextString().also {
                        require(it.matches(Regex("-?(0|[1-9][0-9]*)")))
                    }.toIntOrNull() ?: error("Invalid integer")
                    else -> throw IllegalArgumentException("Only scalar action fields are supported")
                }
                json.put(key,value)
            }
            reader.endObject()
            require(reader.peek() == JsonToken.END_DOCUMENT)
        }
        val action=json.get("action")
        require(action is String)
        val fields=when(action) {
            "open" -> setOf("action","name")
            "wait" -> setOf("action","seconds")
            "click","long_press","submit_editor","select_all","copy","paste" -> setOf("action","index")
            "type" -> setOf("action","index","text")
            "scroll" -> setOf("action","index","forward")
            "swipe" -> setOf("action","direction")
            "report" -> setOf("action","message")
            "blocked" -> setOf("action","reason")
            "back","home","finish" -> setOf("action")
            else -> throw IllegalArgumentException("Unsupported action")
        }
        require(keys == fields) { "Unexpected or missing action fields" }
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
        return when (action) {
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
