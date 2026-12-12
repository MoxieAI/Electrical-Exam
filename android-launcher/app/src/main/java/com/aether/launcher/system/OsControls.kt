package com.aether.launcher.system

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** How the phone is online right now. */
enum class Net { NONE, WIFI, CELL, ETHERNET }

enum class Ringer { RING, VIBRATE, SILENT }

/** A snapshot of the phone's switches, for the status bar and the control center. */
data class DeviceStatus(
    val net: Net = Net.NONE,
    /** 0..4 bars for Wi-Fi or mobile signal, -1 when unknown. */
    val bars: Int = -1,
    val vpn: Boolean = false,
    val airplane: Boolean = false,
    /** Null when the phone won't say. */
    val bluetooth: Boolean? = null,
    val torch: Boolean = false,
    val hasTorch: Boolean = false,
    val ringer: Ringer = Ringer.RING,
    val dnd: Boolean = false,
    val dndAccess: Boolean = false,
    val location: Boolean = false,
    val autoRotate: Boolean = true,
    val canWriteSettings: Boolean = false,
    /** 0..1 */
    val brightness: Float = 0.5f,
    val autoBrightness: Boolean = false,
    /** 0..1 */
    val mediaVolume: Float = 0.5f,
    /** 0..1 */
    val ringVolume: Float = 0.5f,
    /** 0..1 */
    val alarmVolume: Float = 0.5f,
    /** How long the screen stays on untouched, in milliseconds. */
    val screenTimeout: Int = 30_000,
    val batterySaver: Boolean = false,
    /** Null on phones without NFC. */
    val nfc: Boolean? = null,
    /** The next alarm as the phone's clock writes it ("Fri 7:00 AM"), or null when none is set. */
    val alarm: String? = null,
    /** Bytes free and in all on the phone's own storage; 0 when unknown. */
    val storageFree: Long = 0L,
    val storageTotal: Long = 0L,
    /** Wi-Fi switched on (connected or not); null when the phone won't say. */
    val wifi: Boolean? = null,
    /** Mobile data switched on; null when the phone won't say. */
    val mobileData: Boolean? = null,
    /** Power mode has a shell, so the radio tiles flip in place instead of opening panels. */
    val power: Boolean = false,
    /** Power mode opened phone-wide settings, so the screen and DNS tiles work. */
    val secure: Boolean = false,
    val nightLight: Boolean = false,
    val grayscale: Boolean = false,
    /** Private DNS is set to the ad-blocking server. */
    val blockAds: Boolean = false,
    /** Bedtime is on right now. */
    val bedtime: Boolean = false,
    /** "Until 7:00 AM", "At 10:30 PM" or "Off". */
    val bedtimeNote: String = "Off",
)

/**
 * Reads and flips the phone's switches. What an app may change directly is limited by
 * Android: the torch, media volume, Do Not Disturb (with access) and brightness and rotation
 * (with "modify system settings") work in place; Wi-Fi, mobile data, Bluetooth, airplane mode
 * and location open the system's own panel for that switch instead.
 */
object OsControls {
    private const val TETHER_SETTINGS = "android.settings.TETHER_SETTINGS"
    private const val MOBILE_DATA = "mobile_data"

    @Volatile
    private var torchOn = false
    private var torchId: String? = null
    private var torchWatched = false

    /** Watches the torch so its tile follows changes made anywhere. */
    private fun watchTorch(context: Context) {
        if (torchWatched) return
        torchWatched = true
        val cm = context.getSystemService(CameraManager::class.java) ?: return
        torchId = runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val c = cm.getCameraCharacteristics(id)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()
        runCatching {
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchId) torchOn = enabled
                }
            }, Handler(Looper.getMainLooper()))
        }
    }

    @SuppressLint("MissingPermission")
    fun read(context: Context): DeviceStatus {
        watchTorch(context)
        val cr = context.contentResolver
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
        val net = when {
            caps == null -> Net.NONE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Net.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Net.CELL
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Net.ETHERNET
            else -> Net.NONE
        }
        val bars = when (net) {
            Net.WIFI -> if (Build.VERSION.SDK_INT >= 29) caps?.signalStrength?.takeIf { it != Int.MIN_VALUE }?.let(::wifiBars) ?: 3 else 3
            Net.CELL -> if (Build.VERSION.SDK_INT >= 28) runCatching { context.getSystemService(TelephonyManager::class.java)?.signalStrength?.level }.getOrNull() ?: -1 else -1
            Net.ETHERNET -> 4
            Net.NONE -> if (Build.VERSION.SDK_INT >= 28) runCatching { context.getSystemService(TelephonyManager::class.java)?.signalStrength?.level }.getOrNull() ?: -1 else -1
        }
        val audio = context.getSystemService(AudioManager::class.java)
        val nm = context.getSystemService(NotificationManager::class.java)
        val ringer = when (runCatching { audio?.ringerMode }.getOrNull()) {
            AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
            else -> Ringer.RING
        }
        fun level(stream: Int): Float {
            val max = runCatching { audio?.getStreamMaxVolume(stream) }.getOrNull()?.coerceAtLeast(1) ?: 1
            val now = runCatching { audio?.getStreamVolume(stream) }.getOrNull() ?: 0
            return (now / max.toFloat()).coerceIn(0f, 1f)
        }
        val disk = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val bt = runCatching { context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled }.getOrNull()
        val loc = if (Build.VERSION.SDK_INT >= 28) runCatching { context.getSystemService(LocationManager::class.java)?.isLocationEnabled }.getOrNull() ?: false else false
        val bright = runCatching { Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS) }.getOrNull()
        return DeviceStatus(
            net = net,
            bars = bars,
            vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
            airplane = runCatching { Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON) == 1 }.getOrDefault(false),
            bluetooth = bt,
            torch = torchOn,
            hasTorch = torchId != null,
            ringer = ringer,
            dnd = SystemActions.doNotDisturb(context),
            dndAccess = runCatching { nm?.isNotificationPolicyAccessGranted }.getOrNull() == true,
            location = loc,
            autoRotate = runCatching { Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION) == 1 }.getOrDefault(true),
            canWriteSettings = Settings.System.canWrite(context),
            brightness = ((bright ?: 128) / 255f).coerceIn(0f, 1f),
            autoBrightness = runCatching { Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC }.getOrDefault(false),
            mediaVolume = level(AudioManager.STREAM_MUSIC),
            ringVolume = level(AudioManager.STREAM_RING),
            alarmVolume = level(AudioManager.STREAM_ALARM),
            screenTimeout = runCatching { Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT) }.getOrDefault(30_000),
            batterySaver = runCatching { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode }.getOrNull() == true,
            nfc = runCatching { NfcAdapter.getDefaultAdapter(context)?.isEnabled }.getOrNull(),
            alarm = nextAlarm(context),
            storageFree = disk?.availableBytes ?: 0L,
            storageTotal = disk?.totalBytes ?: 0L,
            wifi = runCatching { context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled }.getOrNull(),
            mobileData = runCatching { Settings.Global.getInt(cr, MOBILE_DATA) == 1 }.getOrNull(),
            power = runCatching { Power.shell(context) != null }.getOrDefault(false),
            secure = Power.canWriteSecure(context),
            nightLight = PhoneLook.screen(context, PhoneLook.Screen.NIGHT_LIGHT),
            grayscale = PhoneLook.screen(context, PhoneLook.Screen.GRAYSCALE),
            blockAds = PhoneLook.dns(context) == PhoneLook.Dns.BLOCK_ADS,
            bedtime = Bedtime.active(context),
            bedtimeNote = runCatching { Bedtime.note(context) }.getOrDefault("Off"),
        )
    }

    /** The next alarm in the phone's own time format, with the weekday when it isn't today. */
    private fun nextAlarm(context: Context): String? = runCatching {
        val at = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime ?: return null
        val time = DateFormat.getTimeFormat(context).format(Date(at))
        val today = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = at }
        if (then.get(Calendar.YEAR) == today.get(Calendar.YEAR) && then.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
            time
        } else {
            SimpleDateFormat("EEE", Locale.getDefault()).format(Date(at)) + " " + time
        }
    }.getOrNull()

    /** dBm to 0..4 bars, the way the system's own Wi-Fi icon does it. */
    fun wifiBars(dbm: Int): Int = when {
        dbm >= -55 -> 4
        dbm >= -66 -> 3
        dbm >= -77 -> 2
        dbm >= -88 -> 1
        else -> 0
    }

    // ---- Actions. Each returns true when it changed the switch in place. ----

    fun setTorch(context: Context, on: Boolean): Boolean {
        watchTorch(context)
        val id = torchId ?: return false
        return runCatching {
            context.getSystemService(CameraManager::class.java)?.setTorchMode(id, on)
            torchOn = on
        }.isSuccess
    }

    /** Wi-Fi flips directly on Android 9 and older; newer phones show the system's Wi-Fi panel. */
    @Suppress("DEPRECATION")
    fun toggleWifi(context: Context, status: DeviceStatus): Boolean {
        if (Build.VERSION.SDK_INT < 29) {
            val wm = context.applicationContext.getSystemService(WifiManager::class.java)
            if (wm != null && runCatching { wm.setWifiEnabled(!wm.isWifiEnabled) }.getOrDefault(false)) return true
        }
        openPanel(context, Panel.WIFI)
        return false
    }

    enum class Panel { WIFI, INTERNET, BLUETOOTH, AIRPLANE, LOCATION, VOLUME, DISPLAY, SOUND, BATTERY, SAVER, NFC, HOTSPOT, CAST, STORAGE }

    fun openPanel(context: Context, panel: Panel): Boolean {
        val intent = when (panel) {
            Panel.WIFI -> if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
            Panel.INTERNET -> if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_WIRELESS_SETTINGS)
            Panel.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            Panel.AIRPLANE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            Panel.LOCATION -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            Panel.VOLUME -> if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_VOLUME) else Intent(Settings.ACTION_SOUND_SETTINGS)
            Panel.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            Panel.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            Panel.BATTERY -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
            Panel.SAVER -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            Panel.NFC -> if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_NFC) else Intent(Settings.ACTION_NFC_SETTINGS)
            // The hotspot page has no public name; most phones still answer to this one.
            Panel.HOTSPOT -> Intent(TETHER_SETTINGS)
            Panel.CAST -> Intent(Settings.ACTION_CAST_SETTINGS)
            Panel.STORAGE -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        }
        val nearest = when (panel) {
            Panel.SAVER -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
            Panel.HOTSPOT, Panel.NFC, Panel.CAST -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        return start(context, intent) || start(context, nearest) || start(context, Intent(Settings.ACTION_SETTINGS))
    }

    /** Do Not Disturb, in place when Aether has DND access; otherwise opens the access page and returns false. */
    fun setDnd(context: Context, on: Boolean): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            openDndAccess(context)
            return false
        }
        return runCatching {
            nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
        }.isSuccess
    }

    fun openDndAccess(context: Context) = start(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))

    /**
     * Ring, vibrate, silent, ring. Android needs Do Not Disturb access to go in or out of
     * silent; without it this steps between ring and vibrate only.
     */
    fun cycleRinger(context: Context, status: DeviceStatus): Ringer? {
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        val next = when (status.ringer) {
            Ringer.RING -> Ringer.VIBRATE
            Ringer.VIBRATE -> if (status.dndAccess) Ringer.SILENT else Ringer.RING
            Ringer.SILENT -> Ringer.RING
        }
        val mode = when (next) {
            Ringer.RING -> AudioManager.RINGER_MODE_NORMAL
            Ringer.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            Ringer.SILENT -> AudioManager.RINGER_MODE_SILENT
        }
        return if (runCatching { audio.ringerMode = mode }.isSuccess) next else null
    }

    /** The volumes the control center's slider can set. */
    enum class Stream(val label: String, val stream: Int) {
        MEDIA("Media", AudioManager.STREAM_MUSIC),
        RING("Ring", AudioManager.STREAM_RING),
        ALARM("Alarm", AudioManager.STREAM_ALARM),
    }

    /**
     * Sets one volume. Ring going down to nothing would silence the phone, which Android only
     * lets an app do with Do Not Disturb access; without it this stops at the lowest step.
     */
    fun setVolume(context: Context, stream: Stream, level: Float): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        val max = runCatching { audio.getStreamMaxVolume(stream.stream) }.getOrNull() ?: return false
        var step = (level.coerceIn(0f, 1f) * max).roundToInt()
        if (stream == Stream.RING && step == 0 && context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted != true) step = 1
        // The alarm never goes fully quiet from here, so a slip of the finger can't make you oversleep.
        if (stream == Stream.ALARM) step = step.coerceAtLeast(1)
        return runCatching { audio.setStreamVolume(stream.stream, step, 0) }.isSuccess
    }

    /** The steps the screen-timeout tile walks through. */
    val TIMEOUTS = intArrayOf(15_000, 30_000, 60_000, 120_000, 300_000, 600_000, 1_800_000)

    /** The next step after [current], back to the first after the last. */
    fun nextTimeout(current: Int): Int = TIMEOUTS.firstOrNull { it > current } ?: TIMEOUTS[0]

    /** Needs "modify system settings"; returns false (and changes nothing) without it. */
    fun setScreenTimeout(context: Context, millis: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching { Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, millis) }.isSuccess
    }

    /** Needs "modify system settings"; returns false (and changes nothing) without it. */
    fun setBrightness(context: Context, level: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val cr = context.contentResolver
        return runCatching {
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (level.coerceIn(0.01f, 1f) * 255).toInt())
        }.isSuccess
    }

    fun setAutoBrightness(context: Context, on: Boolean): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
        }.isSuccess
    }

    fun setAutoRotate(context: Context, on: Boolean): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching { Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0) }.isSuccess
    }

    fun openWriteSettings(context: Context) =
        start(context, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri()))

    enum class MediaKey(val code: Int) {
        PLAY_PAUSE(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
        NEXT(KeyEvent.KEYCODE_MEDIA_NEXT),
        PREVIOUS(KeyEvent.KEYCODE_MEDIA_PREVIOUS),
    }

    /** Sends a media button press to whatever is playing; works without any permission. */
    fun media(context: Context, key: MediaKey) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, key.code, 0))
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, key.code, 0))
        }
    }

    /** The Android quick settings panel (a hidden API most launchers use; some phones block it). */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandQuickSettings(context: Context): Boolean = try {
        val service = context.getSystemService("statusbar")
        Class.forName("android.app.StatusBarManager").getMethod("expandSettingsPanel").invoke(service)
        true
    } catch (t: Throwable) {
        SystemActions.expandNotifications(context)
    }

    // ---- Shortcuts ----

    fun openCamera(context: Context) = start(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    fun openAlarms(context: Context) =
        start(context, Intent(AlarmClock.ACTION_SHOW_ALARMS)) || start(context, Intent(AlarmClock.ACTION_SET_ALARM))
    fun openCalculator(context: Context) = start(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
    fun openSettings(context: Context) = start(context, Intent(Settings.ACTION_SETTINGS))
    fun openAccessibility(context: Context) = start(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun openUsageAccess(context: Context) =
        start(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, "package:${context.packageName}".toUri())) ||
            start(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

    // ---- Usage access: apps opened outside Aether, for the app switcher. ----

    fun hasUsageAccess(context: Context): Boolean = runCatching {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** When each package was last in front, over the past day. Empty without usage access. */
    fun usageRecents(context: Context, sinceMillis: Long = System.currentTimeMillis() - 86_400_000L): Map<String, Long> {
        if (!hasUsageAccess(context)) return emptyMap()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyMap()
        val out = HashMap<String, Long>()
        runCatching {
            val events = usm.queryEvents(sinceMillis, System.currentTimeMillis())
            val e = UsageEvents.Event()
            @Suppress("DEPRECATION")
            val resumed = if (Build.VERSION.SDK_INT >= 29) UsageEvents.Event.ACTIVITY_RESUMED else UsageEvents.Event.MOVE_TO_FOREGROUND
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                if (e.eventType == resumed && e.packageName != context.packageName) {
                    val prev = out[e.packageName] ?: 0L
                    if (e.timeStamp > prev) out[e.packageName] = e.timeStamp
                }
            }
        }
        return out
    }

    private fun start(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

/**
 * The phone's switches, refreshed every couple of seconds while the home screen is in front
 * (and right away after Aether flips one, via the returned state's [refresh]).
 */
class DeviceStatusState internal constructor(private val context: Context, val state: MutableState<DeviceStatus>) {
    fun refresh() {
        state.value = runCatching { OsControls.read(context) }.getOrDefault(state.value)
    }
    val value get() = state.value
}

@Composable
fun rememberDeviceStatus(enabled: Boolean): DeviceStatusState {
    val context = LocalContext.current
    val holder = remember { DeviceStatusState(context.applicationContext, mutableStateOf(DeviceStatus())) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(enabled, owner) {
        if (!enabled) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                holder.refresh()
                delay(2_500)
            }
        }
    }
    return holder
}
