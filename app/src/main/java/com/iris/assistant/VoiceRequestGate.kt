package com.iris.assistant

/** Main-thread only; one outstanding voice review, invalidated on cancellation or screen lock. */
class VoiceRequestGate {
    data class Request(val id: String,val commandToken: Long,val packageName: String?,val windowId: Int?)
    private var current: Request? = null
    fun begin(token: Long,screen: ScreenController.Snapshot?): Request {
        val request = Request(java.util.UUID.randomUUID().toString(),token,screen?.packageName,screen?.windowId)
        current = request
        return request
    }
    fun consume(id: String,tokenIsCurrent: (Long) -> Boolean): Request? {
        val request = current ?: return null
        if(request.id != id || !tokenIsCurrent(request.commandToken)) return null
        current = null
        return request
    }
    fun cancel(id: String) { if(current?.id == id) current = null }
    fun clear() { current = null }
    companion object {
        fun originMatches(request: Request,screen: ScreenController.Snapshot?): Boolean =
            request.packageName != null && request.windowId != null &&
                screen != null && screen.packageName == request.packageName && screen.windowId == request.windowId
    }
}
