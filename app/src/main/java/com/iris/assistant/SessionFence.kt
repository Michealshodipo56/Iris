package com.iris.assistant

/** Main-thread token gate. A newer command, cancellation or lock invalidates older callbacks. */
class SessionFence {
    private var generation = 0L
    fun advance(): Long { generation++; return generation }
    fun isCurrent(token: Long): Boolean = generation == token
}
