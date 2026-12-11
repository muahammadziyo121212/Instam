package com.example.domain

data class WakeWordMatch(
    val detected: Boolean,
    val extractedCommand: String
)

object WakeWordMatcher {

    private val wakeWordRegex = Regex(
        pattern = "(?:^|\\s)(?:hey\\s+|salom\\s+|ok\\s+|oy\\s+|эй\\s+|привет\\s+)?(jarvis|jarviz|jarves|jarvish|jarvisim|jarvisjon|жарвис|джарвис|ярвис)(?=\\s|[,.!?:;]|$)",
        option = RegexOption.IGNORE_CASE
    )

    private val cameraKeywords = listOf(
        "kamera", "camera", "камера", "rasmga ol", "selfie", "selfi",
        "video yoz", "video ol", "take photo", "take a photo", "record video",
        "qr skan", "fonar", "chiroq", "flashlight", "torch"
    )

    private val privateDataKeywords = listOf(
        "kontakt", "contacts", "контакт", "sms", "xabarlarimni", "xabar o'qi",
        "read messages", "call log", "qo'ng'iroqlar tarixi", "galereya",
        "gallery", "rasmlarim", "fayllarim", "my files", "parol", "password",
        "joylashuvim", "my location", "gps"
    )

    fun match(transcript: String): WakeWordMatch {
        val normalized = transcript.trim()
        if (normalized.isEmpty()) {
            return WakeWordMatch(detected = false, extractedCommand = "")
        }
        val matchResult = wakeWordRegex.find(normalized)
            ?: return WakeWordMatch(detected = false, extractedCommand = "")

        val trailing = normalized.substring(matchResult.range.last + 1)
            .trimStart(' ', ',', '.', '!', '?', ':', ';', '-')
            .trim()

        return WakeWordMatch(
            detected = true,
            extractedCommand = trailing
        )
    }

    fun detectLocalPrivacyViolation(prompt: String): PrivacyViolation? {
        val lower = prompt.lowercase()
        if (cameraKeywords.any { it in lower }) {
            return PrivacyViolation.CAMERA_FORBIDDEN
        }
        if (privateDataKeywords.any { it in lower }) {
            return PrivacyViolation.PRIVATE_DATA_FORBIDDEN
        }
        return null
    }
}

enum class PrivacyViolation {
    CAMERA_FORBIDDEN,
    PRIVATE_DATA_FORBIDDEN
}
