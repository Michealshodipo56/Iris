package com.iris.assistant

/** Bounded in-memory dialogue. Raw screen observations and action payloads are never retained. */
class ConversationMemory {
    private val turns = ArrayDeque<Pair<String, String>>()
    fun remember(goal: String, response: String) {
        val question = goal.trim().take(1200)
        val answer = response.trim().take(2000)
        if (question.isEmpty() || answer.isEmpty()) return
        turns.addLast(question to answer)
        while (turns.size > 4) turns.removeFirst()
    }
    fun context(): String = turns.mapIndexed { i, (goal, response) ->
        "Turn ${i + 1} user: $goal\nTurn ${i + 1} assistant: $response"
    }.joinToString("\n")
    fun clear() = turns.clear()
}
