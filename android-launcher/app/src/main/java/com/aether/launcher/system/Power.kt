package com.aether.launcher.system

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.annotation.VisibleForTesting
import androidx.core.net.toUri
import com.aether.launcher.data.Prefs
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Where Power mode's shell comes from. */
enum class Via(val label: String) { SHIZUKU("Shizuku"), ROOT("root") }

/** Runs shell commands with the phone's shell rights, which an app doesn't have on its own. Call it off the main thread. */
interface Shell {
    val via: Via
    fun run(command: String): ShellResult
}

/** How much of Power mode is open right now. */
enum class PowerLevel {
    /** An app's usual rights only. */
    LOCKED,

    /** Secure settings can be written (granted once from a computer, Shizuku or root), but there's no shell. */
    SETTINGS,

    /** A shell through Shizuku or root: everything. */
    FULL,
}

/**
 * Power mode: Aether reaching past what a home screen app may do, into the phone's own
 * switches. Android gives that to the phone's shell, not to apps, so it opens with a one-time
 * unlock the user does: Shizuku (an app that lends its shell, started with wireless debugging),
 * one ADB command from a computer, or root.
 */
object Power {
    /** Tests put a pretend shell here. */
    @VisibleForTesting
    @Volatile
    internal var testShell: Shell? = null

    /** Whether Aether may write secure and global settings itself. */
    fun canWriteSecure(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** The shell to use: Shizuku when it's running and allowed, else root when the user picked it, else none. */
    fun shell(context: Context): Shell? {
        testShell?.let { return it }
        if (ShizukuBridge.status(context) == ShizukuBridge.Status.READY) return ShizukuBridge.Bridge(context.applicationContext)
        if (Prefs(context).powerRoot) return RootShell
        return null
    }

    fun level(context: Context): PowerLevel = when {
        shell(context) != null -> PowerLevel.FULL
        canWriteSecure(context) -> PowerLevel.SETTINGS
        else -> PowerLevel.LOCKED
    }

    /** The ADB command that unlocks phone-wide settings from a computer, for this app. */
    fun adbCommand(context: Context): String = "adb shell ${PowerCommands.grantSecure(context.packageName)}"

    /** Grants Aether secure settings through the shell; true when it holds them afterwards. */
    fun grantSecure(context: Context, shell: Shell): Boolean {
        if (canWriteSecure(context)) return true
        shell.run(PowerCommands.grantSecure(context.packageName))
        return canWriteSecure(context)
    }
}

/** Root, through the `su` that root apps put on a rooted phone. */
object RootShell : Shell {
    override val via = Via.ROOT

    private val PLACES = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su", "/system/sbin/su", "/vendor/bin/su",
    )

    /** Whether a `su` can be seen. Some root apps hide it from other apps until they're allowed, so this is a hint. */
    fun present(): Boolean = PLACES.any { runCatching { File(it).exists() }.getOrDefault(false) }

    override fun run(command: String): ShellResult = Proc.run(listOf("su", "-c", command))

    /** Asks for root (the root app shows its own prompt); true when it was given. */
    fun request(): Boolean = run("id").let { it.ok && it.out.contains("uid=0") }
}

/**
 * Shizuku: an app that runs a small service with the phone's shell rights once it's started
 * with wireless debugging (or root), and lends it to apps the user allows. Aether asks it to
 * run [ShellService] and sends commands there.
 */
object ShizukuBridge {
    const val PACKAGE = "moe.shizuku.privileged.api"
    private const val ASK_CODE = 0xAE7
    private const val BIND_SECONDS = 8L

    enum class Status { NOT_INSTALLED, NOT_RUNNING, TOO_OLD, NEEDS_PERMISSION, READY }

    fun installed(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(PACKAGE, 0) }.isSuccess

    fun status(context: Context): Status {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) return if (installed(context)) Status.NOT_RUNNING else Status.NOT_INSTALLED
        // User services, which Aether's shell runs as, came with Shizuku 11.
        if (runCatching { Shizuku.isPreV11() || Shizuku.getVersion() < 11 }.getOrDefault(true)) return Status.TOO_OLD
        val granted = runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        return if (granted) Status.READY else Status.NEEDS_PERMISSION
    }

    /** Shows Shizuku's own "allow Aether?" prompt; [onResult] runs on the main thread. */
    fun ask(onResult: (Boolean) -> Unit) {
        val listener = object : Shizuku.OnRequestPermissionResultListener {
            override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                if (requestCode != ASK_CODE) return
                Shizuku.removeRequestPermissionResultListener(this)
                onResult(grantResult == PackageManager.PERMISSION_GRANTED)
            }
        }
        runCatching {
            Shizuku.addRequestPermissionResultListener(listener)
            Shizuku.requestPermission(ASK_CODE)
        }.onFailure {
            runCatching { Shizuku.removeRequestPermissionResultListener(listener) }
            onResult(false)
        }
    }

    /** Opens Shizuku, where it's started. */
    fun open(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(PACKAGE) ?: return false
        return runCatching { context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    /** Shizuku's page in the phone's app store, or on the web when there's no store. */
    fun get(context: Context): Boolean {
        fun go(uri: String) = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        return go("market://details?id=$PACKAGE") || go("https://play.google.com/store/apps/details?id=$PACKAGE")
    }

    // ---- Aether's shell, run by Shizuku ----

    @Volatile
    private var service: IAetherShell? = null

    @Volatile
    private var waiting: CountDownLatch? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = binder?.takeIf { it.pingBinder() }?.let { IAetherShell.Stub.asInterface(it) }
            waiting?.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }
    }

    private fun args(context: Context): Shizuku.UserServiceArgs {
        val version = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
        }.getOrDefault(1)
        return Shizuku.UserServiceArgs(ComponentName(context.packageName, ShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("power")
            // A new version of Aether gets a fresh shell process running its own code.
            .version(version)
    }

    /** The shell service, started first when needed. Waits for Shizuku, so never call it on the main thread. */
    private fun bind(context: Context): IAetherShell? {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return it }
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        val latch = CountDownLatch(1)
        waiting = latch
        if (runCatching { Shizuku.bindUserService(args(context), connection) }.isFailure) return null
        latch.await(BIND_SECONDS, TimeUnit.SECONDS)
        return service
    }

    fun run(context: Context, command: String): ShellResult {
        val shell = bind(context) ?: return ShellResult(Proc.FAILED, "Shizuku didn't start Aether's shell. Open Shizuku and check it's running")
        return try {
            ShellResult.decode(shell.run(command))
        } catch (e: RemoteException) {
            service = null
            ShellResult(Proc.FAILED, e.message ?: "Lost the connection to Shizuku")
        } catch (e: RuntimeException) {
            service = null
            ShellResult(Proc.FAILED, e.message ?: "Shizuku refused the command")
        }
    }

    /** A [Shell] that runs through Shizuku. */
    class Bridge(private val context: Context) : Shell {
        override val via = Via.SHIZUKU
        override fun run(command: String): ShellResult = run(context, command)
    }
}

/** The phone switches the shell can flip in place, which apps on their own can only open a panel for. */
enum class PhoneSwitch(val label: String) {
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    MOBILE_DATA("Mobile data"),
    AIRPLANE("Airplane mode"),
    LOCATION("Location"),
    NFC("NFC"),
    BATTERY_SAVER("Battery saver"),
}

/** The four ways to restart, from the power menu. */
enum class Restart(val label: String, val warning: String) {
    RESTART("Restart", "The phone restarts now. Anything unsaved in other apps is lost."),
    POWER_OFF("Power off", "The phone turns off now. Hold the power button to turn it back on."),
    RECOVERY("Recovery", "The phone restarts into recovery, a menu outside Android. Pick \"Reboot system now\" there to come back."),
    BOOTLOADER("Bootloader", "The phone restarts into the bootloader, a screen outside Android. Pick \"Start\" there to come back."),
}

/**
 * The shell commands behind Power mode, built in one place so they can be checked without a
 * phone. Package names are checked before they go anywhere near a command.
 */
object PowerCommands {
    private val PACKAGE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

    fun validPackage(name: String): Boolean = name.length <= 255 && PACKAGE.matches(name)

    fun grantSecure(pkg: String): String = "pm grant ${checked(pkg)} ${Manifest.permission.WRITE_SECURE_SETTINGS}"

    /**
     * One-tap setup: each step and its command, in order. [listener] and [keyboard] are
     * flattened component names. System actions has no command: it's switched on through
     * secure settings once the first step has unlocked them, beside the services already on.
     */
    fun setup(pkg: String, listener: String, keyboard: String): List<Pair<SetupStep, String?>> {
        val p = checked(pkg)
        return listOf(
            SetupStep.SECURE to grantSecure(p),
            SetupStep.NOTIFICATIONS to "cmd notification allow_listener ${checkedComponent(listener)}",
            SetupStep.USAGE to "appops set $p GET_USAGE_STATS allow",
            SetupStep.WRITE_SETTINGS to "appops set $p WRITE_SETTINGS allow",
            SetupStep.DND to "cmd notification allow_dnd $p",
            SetupStep.SYSTEM_ACTIONS to null,
            SetupStep.KEYBOARD to "ime enable ${checkedComponent(keyboard)}",
        )
    }

    fun switch(which: PhoneSwitch, on: Boolean): String {
        val en = if (on) "enable" else "disable"
        return when (which) {
            // Android 11 and newer answer to cmd; older phones to svc.
            PhoneSwitch.WIFI -> "cmd wifi set-wifi-enabled ${if (on) "enabled" else "disabled"} || svc wifi $en"
            PhoneSwitch.BLUETOOTH -> "cmd bluetooth_manager $en || svc bluetooth $en"
            PhoneSwitch.MOBILE_DATA -> "svc data $en"
            PhoneSwitch.AIRPLANE -> "cmd connectivity airplane-mode $en"
            PhoneSwitch.LOCATION -> "cmd location set-location-enabled $on || settings put secure location_mode ${if (on) 3 else 0}"
            PhoneSwitch.NFC -> "svc nfc $en"
            PhoneSwitch.BATTERY_SAVER -> "cmd power set-mode ${if (on) 1 else 0} || settings put global low_power ${if (on) 1 else 0}"
        }
    }

    fun freeze(pkg: String): String = "pm disable-user --user 0 ${checked(pkg)}"
    fun unfreeze(pkg: String): String = "pm enable --user 0 ${checked(pkg)}"
    fun forceStop(pkg: String): String = "am force-stop ${checked(pkg)}"

    /** Lists frozen apps, one "package:name" a line. */
    const val FROZEN = "pm list packages -d"

    fun restart(how: Restart): String = when (how) {
        Restart.RESTART -> "svc power reboot"
        Restart.POWER_OFF -> "svc power shutdown"
        Restart.RECOVERY -> "svc power reboot recovery"
        Restart.BOOTLOADER -> "svc power reboot bootloader"
    }

    /** Display size: a density in dpi, or back to the phone's own with null. Kept to a sane range so the screen stays usable. */
    fun density(dpi: Int?): String = if (dpi == null) "wm density reset" else "wm density ${dpi.coerceIn(MIN_DPI, MAX_DPI)}"

    const val MIN_DPI = 240
    const val MAX_DPI = 720

    /** Package names from [FROZEN]'s output. */
    fun parsePackages(out: String): List<String> =
        out.lineSequence().map { it.trim().removePrefix("package:") }.filter { validPackage(it) }.distinct().sorted().toList()

    private fun checked(pkg: String): String {
        require(validPackage(pkg)) { "Not a package name: $pkg" }
        return pkg
    }

    private fun checkedComponent(component: String): String {
        val (pkg, cls) = component.split('/').takeIf { it.size == 2 } ?: throw IllegalArgumentException("Not a component: $component")
        require(validPackage(pkg) && Regex("^\\.?[A-Za-z0-9_.$]+$").matches(cls)) { "Not a component: $component" }
        return component
    }
}

/** What one-tap setup turns on. */
enum class SetupStep(val label: String) {
    SECURE("Phone-wide settings"),
    NOTIFICATIONS("Notification access"),
    USAGE("Usage access"),
    WRITE_SETTINGS("Modify system settings"),
    DND("Do Not Disturb access"),
    SYSTEM_ACTIONS("System actions"),
    KEYBOARD("Chrome Keys in the keyboard list"),
}

/**
 * Apps Power mode never freezes or stops: Android itself, the parts that keep calls, settings,
 * installs and the keyboard working, Shizuku and root (which Power mode runs on), Aether, and
 * whatever is the phone's dialer, messages, home and keyboard right now.
 */
object Protected {
    private val ALWAYS = setOf(
        "android", "com.android.systemui", "com.android.settings", "com.android.phone", "com.android.shell",
        "com.android.providers.settings", "com.android.providers.telephony", "com.android.providers.media",
        "com.android.server.telecom", "com.android.bluetooth", "com.android.nfc", "com.android.networkstack",
        "com.google.android.networkstack", "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller", "com.google.android.gms",
        "com.google.android.gsf", "com.android.vending", "com.android.dialer", "com.google.android.dialer",
        "com.android.inputmethod.latin", "com.google.android.inputmethod.latin", "com.android.launcher3",
        "com.google.android.apps.nexuslauncher", "com.android.emergency", "com.google.android.apps.safetyhub",
        "com.android.se", "com.android.wifi.resources", "com.google.android.ext.services", "com.android.ext.services",
        ShizukuBridge.PACKAGE, "com.topjohnwu.magisk", "me.weishu.kernelsu",
    )

    fun packages(context: Context): Set<String> {
        val now = buildSet {
            add(context.packageName)
            runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()?.let(::add)
            runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()?.let(::add)
            runCatching {
                context.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
            }.getOrNull()?.let(::add)
            runCatching { Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) }
                .getOrNull()?.substringBefore('/')?.takeIf { it.isNotBlank() }?.let(::add)
        }
        return ALWAYS + now
    }

    fun isProtected(context: Context, pkg: String): Boolean = !PowerCommands.validPackage(pkg) || pkg in packages(context)
}

/** Power mode's actions, each through a [Shell]. All block, so run them off the main thread. */
object PowerActions {
    /** Runs one-tap setup; each step with whether it worked. */
    fun setup(context: Context, shell: Shell): List<Pair<SetupStep, Boolean>> {
        val pkg = context.packageName
        val listener = ComponentName(context, NotificationListener::class.java).flattenToShortString()
        val access = ComponentName(context, AetherAccessService::class.java).flattenToShortString()
        val keyboard = ComponentName(context, ChromeKeysService::class.java).flattenToShortString()
        return PowerCommands.setup(pkg, listener, keyboard).map { (step, command) ->
            val ok = when {
                step == SetupStep.SECURE -> Power.grantSecure(context, shell)
                command == null -> Power.canWriteSecure(context) && PhoneLook.enableService(context, access)
                else -> shell.run(command).ok
            }
            step to ok
        }
    }

    fun switch(shell: Shell, which: PhoneSwitch, on: Boolean): ShellResult = shell.run(PowerCommands.switch(which, on))

    /** Freezes an app: it stays installed, with its data, but can't open or run until unfrozen. */
    fun freeze(context: Context, shell: Shell, pkg: String): ShellResult =
        if (Protected.isProtected(context, pkg)) ShellResult(Proc.FAILED, "That one keeps the phone working, so it stays on") else shell.run(PowerCommands.freeze(pkg))

    fun unfreeze(shell: Shell, pkg: String): ShellResult =
        if (!PowerCommands.validPackage(pkg)) ShellResult(Proc.FAILED, "Not an app") else shell.run(PowerCommands.unfreeze(pkg))

    fun forceStop(context: Context, shell: Shell, pkg: String): ShellResult =
        if (Protected.isProtected(context, pkg)) ShellResult(Proc.FAILED, "That one keeps the phone working, so it keeps running") else shell.run(PowerCommands.forceStop(pkg))

    fun frozen(shell: Shell): List<String> = shell.run(PowerCommands.FROZEN).let { if (it.ok) PowerCommands.parsePackages(it.out) else emptyList() }

    fun restart(shell: Shell, how: Restart): ShellResult = shell.run(PowerCommands.restart(how))

    fun density(shell: Shell, dpi: Int?): ShellResult = shell.run(PowerCommands.density(dpi))
}
