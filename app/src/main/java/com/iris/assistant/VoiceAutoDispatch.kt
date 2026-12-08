package com.iris.assistant

/** Only single-step, recognized offline requests bypass the review button. */
object VoiceAutoDispatch {
    fun command(transcript: String, wakePhrase: String): String? {
        val spoken = transcript.trim()
        if(spoken.isEmpty()) return null
        val command = if(spoken.equals("close",true)) "turn off Iris" else spoken
        return command.takeIf { LocalRequest.parse(it,wakePhrase) != null }
    }
}
