package com.iris.assistant

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.*
import org.hamcrest.Matchers.anyOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceSmokeTest {
    @Test fun settingsAndDocumentNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("iris")).check(matches(isDisplayed()))
            onView(withText("Your everyday companion")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(anyOf(withText("Activate Iris"),withText("Turn Iris off"))).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Open ChatGPT")).check(doesNotExist())
            onView(withText("Open ChatGPT and arm Iris")).check(doesNotExist())
            onView(withContentDescription("Open settings")).perform(click())
            onView(withText("Inspect a document")).perform(scrollTo(),click())
            onView(withText("Choose document")).check(matches(isDisplayed()))
            onView(withText("Close")).perform(scrollTo(),click())
            onView(withText("Inspect a document")).perform(scrollTo()).check(matches(isDisplayed()))
        }
    }
    @Test fun cancelDocumentCreation() {
        ActivityScenario.launch(FileActivity::class.java).use {
            onView(withText("Create text document")).perform(scrollTo(),click())
            onView(withHint("Enter text for a new document")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
            onView(withText("Choose document")).check(matches(isDisplayed()))
        }
    }
    @Test fun companionPreferencesCanBeOpenedAndCancelled() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("Appearance & position")).perform(scrollTo(),click())
            onView(withText("Animate the companion")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
            onView(withContentDescription("Open settings")).perform(click())
            onView(withText("Attention bell")).perform(scrollTo(),click())
            onView(withText("Play the attention bell")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
        }
    }
    @Test fun invalidProviderProbeDoesNotRequireNetwork() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("AI connection")).perform(scrollTo(),click())
            onView(withText("Find models")).perform(scrollTo(),click())
            onView(withText("Paste your API key first.")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
        }
    }
    @Test fun providerConfigurationCanBeCancelled() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("AI connection")).perform(scrollTo(),click())
            onView(withHint("Paste your AI API key")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
            onView(withText("AI connection")).perform(scrollTo()).check(matches(isDisplayed()))
        }
    }
    @Test fun guidedSetupCanBeOpenedAndDismissed() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withContentDescription("Open settings")).perform(click())
            onView(withText("Set up Iris")).perform(scrollTo(),click())
            onView(withText("Make Iris available everywhere")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Accessibility")).perform(scrollTo()).check(matches(isDisplayed()))
            scenario.recreate()
            onView(withText("Make Iris available everywhere")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Not now")).perform(scrollTo(),click())
            onView(withText("Your everyday companion")).perform(scrollTo()).check(matches(isDisplayed()))
        }
    }
}
