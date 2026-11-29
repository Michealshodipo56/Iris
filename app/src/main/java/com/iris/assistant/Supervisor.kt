package com.iris.assistant

/** Pure, bounded session policy. No Android dependencies. */
class Supervisor(private val limit: Int = 10, private val cooldown: Long = 60_000L) {
    var sent = 0
        private set
    private var lastSend: Long? = null
    private var previous: String? = null
    private var stableSince = 0L
    private var consumed: String? = null
    fun eligible(now: Long, fingerprint: String, ready: Boolean): Boolean {
        if (!ready || fingerprint.isBlank()) { previous = null; return false }
        if (previous != fingerprint) { previous = fingerprint; stableSince = now; return false }
        return sent < limit && consumed != fingerprint && now - stableSince >= 15_000L &&
            (lastSend?.let { now - it >= cooldown } ?: true)
    }
    fun record(now: Long, fingerprint: String) { sent++; lastSend = now; consumed = fingerprint; previous = null }
    fun exhausted() = sent >= limit
}
