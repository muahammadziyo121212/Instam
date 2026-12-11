package com.example.model

enum class JarvisActionType(val wireValue: String, val uzbekLabel: String) {
    NONE("NONE", "Suhbat"),
    VOLUME_UP("VOLUME_UP", "Ovozni oshirish"),
    VOLUME_DOWN("VOLUME_DOWN", "Ovozni pasaytirish"),
    VOLUME_MUTE("VOLUME_MUTE", "Ovozni o‘chirish"),
    VOLUME_UNMUTE("VOLUME_UNMUTE", "Ovozni yoqish"),
    VOLUME_SET_PERCENT("VOLUME_SET_PERCENT", "Ovoz darajasini sozlash"),
    MEDIA_PLAY_PAUSE("MEDIA_PLAY_PAUSE", "Musiqa ijro / pauza"),
    MEDIA_NEXT("MEDIA_NEXT", "Keyingi trek"),
    MEDIA_PREVIOUS("MEDIA_PREVIOUS", "Oldingi trek"),
    SET_ALARM("SET_ALARM", "Budilnik o‘rnatish"),
    SET_TIMER("SET_TIMER", "Taymer o‘rnatish"),
    OPEN_WIFI_SETTINGS("OPEN_WIFI_SETTINGS", "Wi-Fi sozlamalari"),
    OPEN_BLUETOOTH_SETTINGS("OPEN_BLUETOOTH_SETTINGS", "Bluetooth sozlamalari"),
    OPEN_SOUND_SETTINGS("OPEN_SOUND_SETTINGS", "Ovoz sozlamalari"),
    OPEN_DISPLAY_SETTINGS("OPEN_DISPLAY_SETTINGS", "Ekran sozlamalari"),
    OPEN_SETTINGS("OPEN_SETTINGS", "Tizim sozlamalari"),
    OPEN_CALCULATOR("OPEN_CALCULATOR", "Kalkulyator"),
    WEB_SEARCH("WEB_SEARCH", "Internet qidiruv"),
    OPEN_MAPS("OPEN_MAPS", "Xarita"),
    OPEN_YOUTUBE("OPEN_YOUTUBE", "YouTube"),
    GET_BATTERY_STATUS("GET_BATTERY_STATUS", "Batareya holati"),
    GET_TIME_DATE("GET_TIME_DATE", "Vaqt va sana"),
    BLOCKED_CAMERA("BLOCKED_CAMERA", "Kamera bloklandi"),
    BLOCKED_PRIVATE_DATA("BLOCKED_PRIVATE_DATA", "Shaxsiy maʼlumot bloklandi");

    companion object {
        fun fromWire(value: String?): JarvisActionType {
            return entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

data class JarvisAiDecision(
    val spokenReply: String,
    val actionType: JarvisActionType,
    val queryParam: String? = null,
    val numberParam: Int? = null,
    val minuteParam: Int? = null
)

enum class JarvisEngineState {
    IDLE,
    WAKE_STANDBY,
    LISTENING_COMMAND,
    THINKING,
    SPEAKING,
    ERROR
}

enum class CommandSource(val uzbekLabel: String) {
    WAKE_WORD_BACKGROUND("Fon uyg‘otish (\"Jarvis\")"),
    VOICE_HUD("Ovozli buyruq"),
    TEXT_HUD("Matnli buyruq")
}

data class ActionExecutionOutcome(
    val executed: Boolean,
    val blockedForPrivacy: Boolean,
    val detailMessage: String
)

data class JarvisLogEntry(
    val id: String,
    val timestampMillis: Long,
    val userPrompt: String,
    val jarvisReply: String,
    val actionType: JarvisActionType,
    val actionOutcome: ActionExecutionOutcome,
    val source: CommandSource
)

enum class SpeechLanguage(
    val code: String,
    val uzbekTitle: String,
    val bcp47Tag: String
) {
    UZBEK("uz", "O‘zbekcha", "uz-UZ"),
    ENGLISH("en", "English", "en-US"),
    RUSSIAN("ru", "Русский", "ru-RU");

    companion object {
        fun fromCode(code: String?): SpeechLanguage {
            return entries.firstOrNull { it.code == code } ?: UZBEK
        }
    }
}

data class JarvisUserPreferences(
    val backgroundWakeEnabled: Boolean = true,
    val voiceReplyEnabled: Boolean = true,
    val speechLanguage: SpeechLanguage = SpeechLanguage.UZBEK,
    val instagramAccessToken: String = "",
    val useLiveInstagramMode: Boolean = false
)
