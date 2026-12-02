package com.iris.assistant

import java.text.Normalizer
import java.util.Locale

/** Exact package/name first; normalized spoken labels only when the result is unique. */
object AppNameResolver {
    private fun normalized(value: String): String =
        Normalizer.normalize(value,Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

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
