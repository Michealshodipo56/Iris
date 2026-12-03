package com.iris.assistant

/** Disconnect callbacks are never called while holding the registry lock. */
class RequestCancellation {
    private val lock = Any()
    private var epoch = 0L
    private val pending = mutableSetOf<() -> Unit>()
    fun token(): Long = synchronized(lock) { epoch }
    fun isCurrent(token: Long): Boolean = synchronized(lock) { token == epoch }
    fun register(token: Long, disconnect: () -> Unit): Boolean {
        val accepted = synchronized(lock) {
            if (token != epoch) false else { pending.add(disconnect); true }
        }
        if (!accepted) runCatching(disconnect)
        return accepted
    }
    fun release(disconnect: () -> Unit) { synchronized(lock) { pending.remove(disconnect) } }
    fun cancel() {
        val callbacks = synchronized(lock) {
            epoch++
            pending.toList().also { pending.clear() }
        }
        callbacks.forEach { runCatching(it) }
    }
}
