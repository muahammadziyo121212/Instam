package com.example

import com.example.domain.PrivacyViolation
import com.example.domain.WakeWordMatcher
import com.example.model.JarvisActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun wakeWordMatcher_detectsStandaloneAndInlineCommands() {
        val standalone = WakeWordMatcher.match("Jarvis")
        assertTrue(standalone.detected)
        assertEquals("", standalone.extractedCommand)

        val inlineUzbek = WakeWordMatcher.match("Salom Jarvis, ovozni ko'tar")
        assertTrue(inlineUzbek.detected)
        assertEquals("ovozni ko'tar", inlineUzbek.extractedCommand)

        val cyrillic = WakeWordMatcher.match("Джарвис soat necha")
        assertTrue(cyrillic.detected)
        assertEquals("soat necha", cyrillic.extractedCommand)

        val unrelated = WakeWordMatcher.match("Bugun ob-havo juda yaxshi")
        assertFalse(unrelated.detected)
    }

    @Test
    fun privacyGuard_blocksCameraAndPersonalData() {
        assertEquals(
            PrivacyViolation.CAMERA_FORBIDDEN,
            WakeWordMatcher.detectLocalPrivacyViolation("Kamerani och va rasmga ol")
        )
        assertEquals(
            PrivacyViolation.CAMERA_FORBIDDEN,
            WakeWordMatcher.detectLocalPrivacyViolation("Chiroqni yoq")
        )
        assertEquals(
            PrivacyViolation.PRIVATE_DATA_FORBIDDEN,
            WakeWordMatcher.detectLocalPrivacyViolation("Kontaktlarimni o'qib ber")
        )
        assertNull(WakeWordMatcher.detectLocalPrivacyViolation("Batareya necha foiz"))
    }

    @Test
    fun actionEnum_parsesWireValuesSafely() {
        assertEquals(JarvisActionType.BLOCKED_CAMERA, JarvisActionType.fromWire("BLOCKED_CAMERA"))
        assertEquals(JarvisActionType.VOLUME_UP, JarvisActionType.fromWire("volume_up"))
        assertEquals(JarvisActionType.NONE, JarvisActionType.fromWire("UNKNOWN_ACTION"))
    }

    @Test
    fun instagramGraphClient_masksTokenSafely() {
        val client = com.example.data.InstagramGraphClient()
        assertEquals("", client.maskToken("   "))
        assertEquals("IGAAQ••••wxyz", client.maskToken("IGAAQ1234567890abcdefwxyz"))
    }
}
