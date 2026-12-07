package com.iris.assistant

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceSmokeTest {
    @Test fun settingsAndDocumentNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("iris")).check(matches(isDisplayed()))
            onView(withText("Meet Iris")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Activate Iris")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Open ChatGPT")).check(doesNotExist())
            onView(withText("Open ChatGPT and arm Iris")).check(doesNotExist())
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
            onView(withText("Attention bell")).perform(scrollTo(),click())
            onView(withText("Play the attention bell")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
        }
    }
    @Test fun invalidProviderProbeDoesNotRequireNetwork() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("Configure AI provider")).perform(scrollTo(),click())
            onView(withText("Test connection")).perform(scrollTo(),click())
            onView(withText("Enter an HTTPS endpoint without embedded credentials, query parameters or fragments.")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
        }
    }
    @Test fun providerConfigurationCanBeCancelled() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("Configure AI provider")).perform(scrollTo(),click())
            onView(withHint("Custom HTTPS chat completions endpoint")).check(matches(isDisplayed()))
            onView(withText("Cancel")).perform(click())
            onView(withText("Configure AI provider")).perform(scrollTo()).check(matches(isDisplayed()))
        }
    }
}
