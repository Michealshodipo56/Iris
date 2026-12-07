package com.iris.assistant

import java.text.Normalizer
import java.util.Locale

/** Local matching only. No category guesses, full inventory upload, or screen-derived search queries. */
object RelevantApps {
    private fun normalized(value: String): String = Normalizer.normalize(value,Normalizer.Form.NFKC)
        .lowercase(Locale.ROOT).map { if (it.isLetterOrDigit() || it == '.') it else ' ' }.joinToString("")
    private val ignored = setOf("open","please","this","that","then","with","from","into","show","read","send","copy","back","home","apps","application","using","continue")
    fun forGoal(goal: String, apps: List<AppLauncher.App>): List<AppLauncher.App> {
        val words = normalized(goal).split(Regex("\\s+")).filter { it.length >= 3 && it !in ignored }.toSet()
        if (words.isEmpty()) return emptyList()
        return apps.filter { app ->
            val label = normalized(app.name).split(Regex("\\s+"))
            app.packageName.lowercase(Locale.ROOT) in words || label.any { part ->
                words.any { word -> part == word || word.length >= 4 && part.endsWith(word) }
            }
        }.distinctBy { it.packageName }.sortedBy { it.packageName }.take(8)
            .map { it.copy(name=it.name.take(100),packageName=it.packageName.take(200)) }
    }
}
