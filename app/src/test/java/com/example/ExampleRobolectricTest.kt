package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FlashCard
import com.example.data.preferences.PreferenceManager
import com.example.util.CardShareHelper
import com.example.util.CardTransferManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Memoria", appName)
    }

    @Test
    fun `test user settings persistence and identity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferenceManager(context)

        prefs.userName = "Alex Dev"
        prefs.userAvatarEmoji = "🚀"
        prefs.lockType = PreferenceManager.LOCK_PIN
        prefs.securityPin = "1234"

        assertEquals("Alex Dev", prefs.userName)
        assertEquals("🚀", prefs.userAvatarEmoji)
        assertEquals(PreferenceManager.LOCK_PIN, prefs.lockType)
        assertEquals("1234", prefs.securityPin)
        assertTrue(prefs.userId.startsWith("MEMORIA-"))

        // Test switching to Biometric lock disables PIN mode
        prefs.isBiometricEnabled = true
        assertEquals(PreferenceManager.LOCK_BIOMETRIC, prefs.lockType)
        assertFalse(prefs.isSecurityPinEnabled)
    }

    @Test
    fun `test card share text formatter`() {
        val card = FlashCard(
            id = 1,
            title = "What is Quantum Entanglement?",
            contentMarkdown = "# Physics Concept\n**Entanglement** is a phenomenon where pairs or groups of particles interact.",
            category = "Physics",
            colorHex = "#6366F1"
        )

        val formattedText = CardShareHelper.formatCardText(card, "Alex")
        assertTrue(formattedText.contains("What is Quantum Entanglement?"))
        assertTrue(formattedText.contains("Physics"))
        assertTrue(formattedText.contains("Entanglement"))
        assertTrue(formattedText.contains("Shared via Memoria"))
        assertTrue(formattedText.contains("Alex"))
    }

    @Test
    fun `test multi card unencrypted zip export`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cards = listOf(
            FlashCard(
                id = 10,
                title = "Mitochondria",
                contentMarkdown = "Powerhouse of the cell",
                category = "Biology",
                colorHex = "#10B981"
            ),
            FlashCard(
                id = 11,
                title = "DNA",
                contentMarkdown = "Genetic blueprint",
                category = "Biology",
                colorHex = "#3B82F6"
            )
        )

        val zipFile = CardTransferManager.exportCardsToZip(
            context = context,
            cards = cards,
            userName = "Dr. Jane",
            userId = "MEMORIA-TEST"
        )

        assertTrue(zipFile.exists())
        assertTrue(zipFile.length() > 0)
        assertTrue(zipFile.name.endsWith(".memoria.zip"))
    }
}
