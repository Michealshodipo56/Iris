package com.iris.assistant

import java.text.Normalizer
import java.util.Locale

/** Exact package/name first; normalized spoken labels only when the result is unique. */
object AppNameResolver {
    private fun normalized(value: String): String =
        Normalizer.normalize(value,Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    fun displayNames(apps: List<AppLauncher.App>): List<String> {
        val distinct = apps.distinctBy { it.name to it.packageName }
        val groups = distinct.groupBy { normalized(it.name) }
        return distinct.map { app ->
            if ((groups[normalized(app.name)]?.map { it.packageName }?.distinct()?.size ?: 0) > 1)
                "${app.name} (${app.packageName})"
            else app.name
        }.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    fun resolve(request: String, apps: List<AppLauncher.App>): String? {
        val name = request.trim()
        if(name.isBlank()) return null
        val packages = apps.filter { it.packageName == name }.map { it.packageName }.distinct()
        if(packages.isNotEmpty()) return packages.singleOrNull()
        val exact = apps.filter { it.name.equals(name,true) }.map { it.packageName }.distinct()
        if(exact.isNotEmpty()) return exact.singleOrNull()
        val key = normalized(name)
        if(key.length < 2) return null
        return apps.filter { normalized(it.name) == key }.map { it.packageName }.distinct().singleOrNull()
    }
}
