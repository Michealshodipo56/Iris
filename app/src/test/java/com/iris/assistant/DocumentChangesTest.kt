package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class DocumentChangesTest {
    @Test fun identifiesActualFirstDifferentLine() {
        val report=DocumentChanges.summary("same\nold\nend","same\nnew\nend")
        assertTrue(report.contains("First difference: line 2"))
        assertTrue(report.contains("Original excerpt:\nold\nend"))
        assertTrue(report.contains("Copy excerpt:\nnew\nend"))
    }
    @Test fun unchangedCopyAndEmptyDocumentAreExplained() {
        assertTrue(DocumentChanges.summary("","").startsWith("No text changes"))
        assertTrue(DocumentChanges.summary("one","").contains("First difference: line 1"))
    }
    @Test fun reviewOfLargeChangesIsBounded() {
        assertTrue(DocumentChanges.summary("a".repeat(65536),"b".repeat(65536)).length < 3000)
    }
}
