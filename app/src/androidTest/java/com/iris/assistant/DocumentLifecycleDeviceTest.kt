package com.iris.assistant

import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DocumentLifecycleDeviceTest {
    @Test fun unsavedPrivateEditorSurvivesRotationInMemory() {
        ActivityScenario.launch(FileActivity::class.java).use { scenario ->
            onView(withText("Create text document")).perform(scrollTo(),click())
            onView(withHint("Enter text for a new document")).perform(replaceText("iris private draft"),closeSoftKeyboard())
            scenario.recreate()
            onView(withHint("Enter text for a new document")).check(matches(withText("iris private draft")))
            onView(withText("Cancel")).perform(click())
            scenario.recreate()
            onView(withText("Create text document")).perform(scrollTo(),click())
            onView(withHint("Enter text for a new document")).check(matches(withText("")))
            onView(withText("Cancel")).perform(click())
        }
    }
    @Test fun rejectsEquivalentDocumentDestinationButAllowsNewDocument() {
        val original=Uri.parse("content://example.docs/document/primary%3Anote.txt")
        val alias=Uri.parse("content://example.docs/tree/primary%3A/document/primary%3Anote.txt")
        assertTrue(DocumentUris.same(alias,original))
        assertFalse(DocumentUris.same(Uri.parse("content://example.docs/document/primary%3Acopy.txt"),original))
        assertFalse(DocumentUris.same(Uri.parse("content://other.docs/document/primary%3Anote.txt"),original))
        assertFalse(DocumentUris.same(original,null))
    }
}
