package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.domain.PhoneActionExecutor
import com.example.domain.PrivacyViolation
import com.example.domain.WakeWordMatcher
import com.example.model.JarvisActionType
import com.example.model.JarvisAiDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is Jarvis`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Jarvis", appName)
    }

    @Test
    fun `manifest never declares camera or personal data permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = packageInfo.requestedPermissions?.toSet().orEmpty()

        assertFalse(Manifest.permission.CAMERA in permissions)
        assertFalse(Manifest.permission.READ_CONTACTS in permissions)
        assertFalse(Manifest.permission.READ_SMS in permissions)
        assertFalse(Manifest.permission.READ_CALL_LOG in permissions)
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in permissions)
        assertFalse(Manifest.permission.READ_EXTERNAL_STORAGE in permissions)
        assertTrue(Manifest.permission.RECORD_AUDIO in permissions)
        assertTrue(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE in permissions)
    }

    @Test
    fun `wake word matcher detects Jarvis alone and with inline command`() {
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
    fun `privacy guard blocks camera and personal data commands`() {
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
    fun `action executor blocks camera even if ai decision attempts it`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val executor = PhoneActionExecutor(context)

        val outcome = executor.execute(
            decision = JarvisAiDecision(
                spokenReply = "Ok",
                actionType = JarvisActionType.BLOCKED_CAMERA
            ),
            originalPrompt = "kamerani yoq"
        )
        assertFalse(outcome.executed)
        assertTrue(outcome.blockedForPrivacy)
    }
}
