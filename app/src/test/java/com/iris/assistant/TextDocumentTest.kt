package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class TextDocumentTest {
    @Test fun preservesUnicodeAndLineEndings() {
        val source = "Hello 🌍\r\nSecond line\n"
        assertEquals(source,TextDocument.read(source.byteInputStream()))
    }
    @Test fun rejectsOversizedAndMalformedDocuments() {
        assertTrue(runCatching { TextDocument.read("x".repeat(65537).byteInputStream()) }.isFailure)
        assertTrue(runCatching { TextDocument.read(byteArrayOf(0xc3.toByte(),0x28).inputStream()) }.isFailure)
        assertTrue(runCatching { TextDocument.read("x\u0000y".byteInputStream()) }.isFailure)
    }
    @Test fun acceptsExactCharacterLimit() {
        val source = "é".repeat(65536)
        assertEquals(source,TextDocument.read(source.byteInputStream()))
    }
}
