package com.samedtevin.ifx

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.samedtevin.ifx.data.UserPreferencesDataStore
import com.samedtevin.ifx.welcome.SavedAccountInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class OwnProfileTest {
    private val google = SavedAccountInfo(fullName = "A. K.", email = "Ada@Example.com", provider = "Google", photoUri = "https://example.com/a.jpg")

    private fun signedInAsAda() = mutablePreferencesOf(
        stringPreferencesKey("saved_full_name") to "Ada Kaya",
        stringPreferencesKey("saved_email") to "ada@example.com",
        stringPreferencesKey("saved_photo_uri") to "file:///avatar.jpg"
    )

    @Test
    fun nameAndPhoto_areStillThereAfterLoggingOut() {
        val prefs = signedInAsAda()
        UserPreferencesDataStore.rememberProfile(prefs)
        UserPreferencesDataStore.forgetSavedAccount(prefs)

        val back = UserPreferencesDataStore.withOwnProfile(prefs, google)
        assertEquals(listOf("Ada Kaya", "AK", "file:///avatar.jpg", "Google"), listOf(back.fullName, back.initials, back.photoUri, back.provider))
    }

    @Test
    fun switchingTheWayToSignIn_keepsThem_butAnotherEmailGetsItsOwn() {
        val prefs = signedInAsAda()
        assertEquals("Ada Kaya", UserPreferencesDataStore.withOwnProfile(prefs, google).fullName)
        val other = google.copy(email = "bo@example.com")
        assertEquals(other, UserPreferencesDataStore.withOwnProfile(prefs, other))
    }
}
