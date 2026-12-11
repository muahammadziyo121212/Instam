package com.example.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import com.example.model.ActionExecutionOutcome
import com.example.model.JarvisActionType
import com.example.model.JarvisAiDecision
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhoneActionExecutor(private val context: Context) {

    fun execute(decision: JarvisAiDecision, originalPrompt: String): ActionExecutionOutcome {
        // Hard privacy enforcement layer independent of AI output
        val localViolation = WakeWordMatcher.detectLocalPrivacyViolation(originalPrompt)
        if (localViolation == PrivacyViolation.CAMERA_FORBIDDEN ||
            decision.actionType == JarvisActionType.BLOCKED_CAMERA
        ) {
            return ActionExecutionOutcome(
                executed = false,
                blockedForPrivacy = true,
                detailMessage = "Kamera va chiroq boshqaruvi xavfsizlik qoidasi bilan bloklangan."
            )
        }
        if (localViolation == PrivacyViolation.PRIVATE_DATA_FORBIDDEN ||
            decision.actionType == JarvisActionType.BLOCKED_PRIVATE_DATA
        ) {
            return ActionExecutionOutcome(
                executed = false,
                blockedForPrivacy = true,
                detailMessage = "Shaxsiy maʼlumotlarga (kontakt, SMS, fayl, joylashuv) kirish bloklangan."
            )
        }

        return when (decision.actionType) {
            JarvisActionType.NONE -> ActionExecutionOutcome(
                executed = true,
                blockedForPrivacy = false,
                detailMessage = "Suhbat javobi berildi"
            )

            JarvisActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "Ovoz ko‘tarildi")
            JarvisActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "Ovoz pasaytirildi")
            JarvisActionType.VOLUME_MUTE -> adjustVolume(AudioManager.ADJUST_MUTE, "Ovoz o‘chirildi")
            JarvisActionType.VOLUME_UNMUTE -> adjustVolume(AudioManager.ADJUST_UNMUTE, "Ovoz yoqildi")
            JarvisActionType.VOLUME_SET_PERCENT -> setVolumePercent(decision.numberParam ?: 50)

            JarvisActionType.MEDIA_PLAY_PAUSE -> dispatchMediaKey(
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                "Media ijro holati almashtirildi"
            )

            JarvisActionType.MEDIA_NEXT -> dispatchMediaKey(
                KeyEvent.KEYCODE_MEDIA_NEXT,
                "Keyingi trekka o‘tildi"
            )

            JarvisActionType.MEDIA_PREVIOUS -> dispatchMediaKey(
                KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                "Oldingi trekka qaytildi"
            )

            JarvisActionType.SET_ALARM -> setAlarm(
                hour = decision.numberParam,
                minute = decision.minuteParam ?: 0,
                label = decision.queryParam
            )

            JarvisActionType.SET_TIMER -> setTimer(
                seconds = (decision.numberParam ?: 60).coerceIn(1, 86_400),
                label = decision.queryParam
            )

            JarvisActionType.OPEN_WIFI_SETTINGS -> openWifiPanel()
            JarvisActionType.OPEN_BLUETOOTH_SETTINGS -> launchActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "Bluetooth sozlamalari ochildi"
            )

            JarvisActionType.OPEN_SOUND_SETTINGS -> launchActivity(
                Intent(Settings.ACTION_SOUND_SETTINGS),
                "Ovoz sozlamalari ochildi"
            )

            JarvisActionType.OPEN_DISPLAY_SETTINGS -> launchActivity(
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
                "Ekran sozlamalari ochildi"
            )

            JarvisActionType.OPEN_SETTINGS -> launchActivity(
                Intent(Settings.ACTION_SETTINGS),
                "Tizim sozlamalari ochildi"
            )

            JarvisActionType.OPEN_CALCULATOR -> openCalculator()
            JarvisActionType.WEB_SEARCH -> openWebSearch(decision.queryParam ?: originalPrompt)
            JarvisActionType.OPEN_MAPS -> openMaps(decision.queryParam ?: "Toshkent")
            JarvisActionType.OPEN_YOUTUBE -> openYouTube(decision.queryParam.orEmpty())
            JarvisActionType.GET_BATTERY_STATUS -> readBatteryStatus()
            JarvisActionType.GET_TIME_DATE -> readTimeDate()
            JarvisActionType.BLOCKED_CAMERA,
            JarvisActionType.BLOCKED_PRIVATE_DATA -> ActionExecutionOutcome(
                executed = false,
                blockedForPrivacy = true,
                detailMessage = "Maxfiylik himoyasi tomonidan rad etildi."
            )
        }
    }

    private fun adjustVolume(direction: Int, successLabel: String): ActionExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionOutcome(false, false, "Audio tizimi topilmadi")
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        return ActionExecutionOutcome(true, false, successLabel)
    }

    private fun setVolumePercent(percent: Int): ActionExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionOutcome(false, false, "Audio tizimi topilmadi")
        val clamped = percent.coerceIn(0, 100)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((clamped / 100f) * maxVol).toInt().coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return ActionExecutionOutcome(true, false, "Ovoz $clamped% ga sozlandi")
    }

    private fun dispatchMediaKey(keyCode: Int, successLabel: String): ActionExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionOutcome(false, false, "Audio tizimi topilmadi")
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return ActionExecutionOutcome(true, false, successLabel)
    }

    private fun setAlarm(hour: Int?, minute: Int, label: String?): ActionExecutionOutcome {
        val h = (hour ?: 7).coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            if (!label.isNullOrBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchActivity(
            intent,
            String.format(Locale.getDefault(), "Budilnik %02d:%02d ga ochildi", h, m)
        )
    }

    private fun setTimer(seconds: Int, label: String?): ActionExecutionOutcome {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            if (!label.isNullOrBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchActivity(intent, "Taymer ($seconds soniya) sozlandi")
    }

    private fun openWifiPanel(): ActionExecutionOutcome {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return launchActivity(intent, "Wi-Fi boshqaruvi ochildi")
    }

    private fun openCalculator(): ActionExecutionOutcome {
        val intent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALCULATOR
        )
        return launchActivity(intent, "Kalkulyator ochildi")
    }

    private fun openWebSearch(query: String): ActionExecutionOutcome {
        val cleanQuery = query.trim().ifEmpty { "Jarvis" }
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra("query", cleanQuery)
        }
        val firstTry = launchActivity(webSearchIntent, "Qidiruv: $cleanQuery")
        if (firstTry.executed) return firstTry

        val encoded = Uri.encode(cleanQuery)
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        )
        return launchActivity(browserIntent, "Brauzerda qidiruv ochildi: $cleanQuery")
    }

    private fun openMaps(place: String): ActionExecutionOutcome {
        val encoded = Uri.encode(place.ifBlank { "Toshkent" })
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
        return launchActivity(intent, "Xarita ochildi: $place")
    }

    private fun openYouTube(query: String): ActionExecutionOutcome {
        val url = if (query.isBlank()) {
            "https://www.youtube.com"
        } else {
            "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        }
        return launchActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "YouTube ochildi")
    }

    private fun readBatteryStatus(): ActionExecutionOutcome {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val level = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val isCharging = batteryManager?.isCharging ?: false
        val statusText = if (level >= 0) {
            if (isCharging) "Batareya $level% — quvvatlanmoqda" else "Batareya $level%"
        } else {
            "Batareya holati tekshirildi"
        }
        return ActionExecutionOutcome(true, false, statusText)
    }

    private fun readTimeDate(): ActionExecutionOutcome {
        val formatted = SimpleDateFormat("HH:mm, dd MMMM yyyy", Locale.getDefault()).format(Date())
        return ActionExecutionOutcome(true, false, "Hozirgi vaqt: $formatted")
    }

    private fun launchActivity(intent: Intent, successMessage: String): ActionExecutionOutcome {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionOutcome(true, false, successMessage)
        } catch (_: ActivityNotFoundException) {
            ActionExecutionOutcome(
                executed = false,
                blockedForPrivacy = false,
                detailMessage = "Ushbu qurilmada mos tizim ilovasi topilmadi"
            )
        } catch (e: SecurityException) {
            ActionExecutionOutcome(
                executed = false,
                blockedForPrivacy = false,
                detailMessage = "Tizim cheklovi sababli ochib bo‘lmadi: ${e.localizedMessage.orEmpty()}"
            )
        }
    }
}
