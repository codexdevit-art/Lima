package com.example.device

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.automation.LimaAccessibilityService
import com.example.automation.LimaNotificationListenerService
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo

data class DeviceExecutionResult(
    val success: Boolean,
    val message: String
)

class DeviceController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private var currentTorchState = false

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val net = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(net)
        val networkStatus = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Linked"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G/LTE Linked"
            else -> "Online"
        }

        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = ((curVol * 100f) / maxVol).toInt()

        val torchCameraId = findFlashCameraId()
        val mediaTitle = readActiveMediaTitle()

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            networkStatus = networkStatus,
            torchOn = currentTorchState,
            torchSupported = torchCameraId != null,
            volumePercent = volPct,
            accessibilityEnabled = isAccessibilityServiceEnabled(),
            notificationAccessEnabled = isNotificationListenerEnabled(),
            activeMediaTitle = mediaTitle
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (LimaAccessibilityService.isConnected.value) return true
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = ComponentName(context, LimaAccessibilityService::class.java).flattenToString()
        return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun isNotificationListenerEnabled(): Boolean {
        if (LimaNotificationListenerService.isConnected.value) return true
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, LimaNotificationListenerService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getInstalledLaunchableApps(): List<InstalledAppInfo> {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val pm = context.packageManager
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) null else InstalledAppInfo(label, pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    fun launchPackage(packageName: String, displayName: String = packageName): DeviceExecutionResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return DeviceExecutionResult(false, "$displayName is not installed or cannot be launched.")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            DeviceExecutionResult(true, "Opening $displayName.")
        }.getOrElse {
            DeviceExecutionResult(false, "Unable to launch $displayName: ${it.localizedMessage}")
        }
    }

    fun openAppByName(nameQuery: String): DeviceExecutionResult {
        val query = nameQuery.trim().lowercase()
        if (query.isBlank()) return DeviceExecutionResult(false, "No application name was provided.")

        if ("youtube" in query) return openYouTube()
        if ("chrome" in query || "browser" in query) return openChrome()
        if ("settings" in query || "setting" in query) return openSettings()
        if ("camera" in query) return openCamera()
        if ("gallery" in query || "photos" in query) return openGallery()

        val apps = getInstalledLaunchableApps()
        val exact = apps.firstOrNull { it.appName.equals(query, ignoreCase = true) }
        val partial = exact ?: apps.firstOrNull { it.appName.lowercase().contains(query) }
        return if (partial != null) {
            launchPackage(partial.packageName, partial.appName)
        } else {
            DeviceExecutionResult(false, "I couldn't find \"$nameQuery\" installed on this device.")
        }
    }

    fun openYouTube(): DeviceExecutionResult {
        val ytPackage = "com.google.android.youtube"
        val intent = context.packageManager.getLaunchIntentForPackage(ytPackage)
        return if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceExecutionResult(true, "Opening YouTube.")
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(webIntent)
                DeviceExecutionResult(true, "YouTube app not found; opening YouTube in browser.")
            }.getOrElse {
                DeviceExecutionResult(false, "YouTube is unavailable on this device.")
            }
        }
    }

    fun searchYouTube(query: String): DeviceExecutionResult {
        if (query.isBlank()) return openYouTube()
        val encoded = Uri.encode(query.trim())
        val ytSearchIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", query.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            if (ytSearchIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(ytSearchIntent)
            } else {
                val urlIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(urlIntent)
            }
            DeviceExecutionResult(true, "Searching YouTube for \"$query\".")
        }.getOrElse {
            DeviceExecutionResult(false, "Unable to search YouTube: ${it.localizedMessage}")
        }
    }

    fun openChrome(): DeviceExecutionResult {
        val chromePkg = "com.android.chrome"
        val launch = context.packageManager.getLaunchIntentForPackage(chromePkg)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            return DeviceExecutionResult(true, "Opening Chrome.")
        }
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(browserIntent)
            DeviceExecutionResult(true, "Chrome not installed; opening default web browser.")
        }.getOrElse {
            DeviceExecutionResult(false, "No web browser is available on this device.")
        }
    }

    fun openSettings(): DeviceExecutionResult {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return DeviceExecutionResult(true, "Opening Android Settings.")
    }

    fun openCamera(): DeviceExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            DeviceExecutionResult(true, "Opening Camera.")
        }.getOrElse {
            DeviceExecutionResult(false, "No camera app is available on this device.")
        }
    }

    fun openGallery(): DeviceExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            type = "image/*"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            DeviceExecutionResult(true, "Opening Gallery.")
        }.getOrElse {
            DeviceExecutionResult(false, "No gallery app is available on this device.")
        }
    }

    fun adjustVolume(mode: String): DeviceExecutionResult {
        val normalized = mode.lowercase()
        val direction = when {
            "up" in normalized || "increase" in normalized || "high" in normalized || "barao" in normalized ->
                AudioManager.ADJUST_RAISE
            "mute" in normalized || "silent" in normalized ->
                AudioManager.ADJUST_MUTE
            "unmute" in normalized ->
                AudioManager.ADJUST_UNMUTE
            else ->
                AudioManager.ADJUST_LOWER
        }
        return runCatching {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val pct = ((cur * 100f) / maxVol).toInt()
            DeviceExecutionResult(true, "Media volume adjusted to $pct%.")
        }.getOrElse {
            DeviceExecutionResult(false, "Volume control restricted by system policy (Do Not Disturb).")
        }
    }

    fun setVolumePercent(percent: Int): DeviceExecutionResult {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt()
        return runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            DeviceExecutionResult(true, "Media volume set to ${percent.coerceIn(0, 100)}%.")
        }.getOrElse {
            DeviceExecutionResult(false, "Unable to modify volume: ${it.localizedMessage}")
        }
    }

    fun controlMedia(action: String): DeviceExecutionResult {
        val keyCode = when (action.lowercase()) {
            "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "pause", "stop" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "prev", "back" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        return runCatching {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            DeviceExecutionResult(true, "Sent media command: ${action.uppercase()}.")
        }.getOrElse {
            DeviceExecutionResult(false, "Media playback control failed: ${it.localizedMessage}")
        }
    }

    fun toggleFlashlight(turnOn: Boolean? = null): DeviceExecutionResult {
        val camId = findFlashCameraId()
            ?: return DeviceExecutionResult(false, "This device/emulator does not have a supported camera flash unit.")
        val targetState = turnOn ?: !currentTorchState
        return runCatching {
            cameraManager.setTorchMode(camId, targetState)
            currentTorchState = targetState
            DeviceExecutionResult(true, if (targetState) "Flashlight turned ON." else "Flashlight turned OFF.")
        }.getOrElse {
            DeviceExecutionResult(false, "Flashlight unavailable: ${it.localizedMessage}")
        }
    }

    private fun findFlashCameraId(): String? {
        return runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private fun readActiveMediaTitle(): String {
        if (!isNotificationListenerEnabled()) {
            return if (audioManager.isMusicActive) "Audio Active" else "Idle"
        }
        return runCatching {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(context, LimaNotificationListenerService::class.java)
            val controllers = msm.getActiveSessions(comp)
            val first = controllers.firstOrNull()
            val title = first?.metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
            title ?: if (audioManager.isMusicActive) "Audio Active" else "Idle"
        }.getOrElse {
            if (audioManager.isMusicActive) "Audio Active" else "Idle"
        }
    }
}
