package com.iris.assistant

import android.net.Uri
import android.provider.DocumentsContract

/** Recognizes tree/document aliases issued by the same Android documents provider. */
object DocumentUris {
    fun same(destination: Uri, source: Uri?): Boolean {
        if (source == null) return false
        if (destination.normalizeScheme() == source.normalizeScheme()) return true
        if (destination.authority != source.authority) return false
        val targetId=runCatching { DocumentsContract.getDocumentId(destination) }.getOrNull()
        val sourceId=runCatching { DocumentsContract.getDocumentId(source) }.getOrNull()
        return targetId != null && sourceId != null && targetId == sourceId
    }
}
