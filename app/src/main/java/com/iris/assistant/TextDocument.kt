package com.iris.assistant

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

object TextDocument {
    const val MAX_CHARS = 65536
    private const val MAX_BYTES = MAX_CHARS * 4
    fun read(input: InputStream): String {
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            require(count > 0 && bytes.size() + count <= MAX_BYTES) { "Document too large" }
            bytes.write(buffer,0,count)
        }
        val decoded = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        require(decoded.length <= MAX_CHARS && '\u0000' !in decoded) { "Unsupported document" }
        return decoded
    }
}
