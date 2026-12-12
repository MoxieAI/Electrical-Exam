package com.aether.launcher

import android.Manifest
import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.system.Net
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.PhoneLook
import com.aether.launcher.system.PhoneSwitch
import com.aether.launcher.system.Power
import com.aether.launcher.system.PowerActions
import com.aether.launcher.system.PowerCommands
import com.aether.launcher.system.PowerLevel
import com.aether.launcher.system.Proc
import com.aether.launcher.system.Protected
import com.aether.launcher.system.Restart
import com.aether.launcher.system.SetupStep
import com.aether.launcher.system.Shell
import com.aether.launcher.system.ShellResult
import com.aether.launcher.system.Via
import com.aether.launcher.ui.os.OsTile
import com.aether.launcher.ui.os.tileState
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** A shell that records what it's asked and answers yes, granting secure settings like the real `pm grant` would. */
class FakeShell(private val app: Application, private val answer: (String) -> ShellResult = { ShellResult(0, "") }) : Shell {
    val ran = mutableListOf<String>()
    override val via = Via.SHIZUKU
    override fun run(command: String): ShellResult {
        ran += command
        if (command.startsWith("pm grant ") && command.endsWith(Manifest.permission.WRITE_SECURE_SETTINGS)) {
            shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        }
        return answer(command)
    }
}

/** Power mode: commands are built safely, the guard holds, settings land where System UI reads them, and setup does it all. */
@RunWith(RobolectricTestRunner::class)
class PowerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val context: Context get() = app

    @Before
    fun locked() {
        shadowOf(app).denyPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        Power.testShell = null
    }

    @After
    fun clear() {
        Power.testShell = null
    }

    private fun unlock() = shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)

    @Test
    fun onlyRealPackageNamesReachTheShell() {
        listOf("com.zorblax.game", "a.b", "com.Example_1.x2").forEach { assertTrue(it, PowerCommands.validPackage(it)) }
        listOf("zorblax", "", "com.zorblax.game; reboot", "com.zorblax game", "com.zorblax.game\nreboot", ".com.x", "com..x", "1com.x", "com.x$(id)")
            .forEach { assertFalse(it, PowerCommands.validPackage(it)) }
        assertThrows(IllegalArgumentException::class.java) { PowerCommands.freeze("com.zorblax.game && reboot") }
        assertThrows(IllegalArgumentException::class.java) { PowerCommands.forceStop("x") }
        assertEquals("pm disable-user --user 0 com.zorblax.game", PowerCommands.freeze("com.zorblax.game"))
        assertEquals("pm enable --user 0 com.zorblax.game", PowerCommands.unfreeze("com.zorblax.game"))
        assertEquals("am force-stop com.zorblax.game", PowerCommands.forceStop("com.zorblax.game"))
        assertEquals("pm grant com.zorblax.game android.permission.WRITE_SECURE_SETTINGS", PowerCommands.grantSecure("com.zorblax.game"))
    }

    @Test
    fun switchesRestartsAndSizesHaveTheirCommands() {
        assertEquals("cmd wifi set-wifi-enabled enabled || svc wifi enable", PowerCommands.switch(PhoneSwitch.WIFI, true))
        assertEquals("cmd bluetooth_manager disable || svc bluetooth disable", PowerCommands.switch(PhoneSwitch.BLUETOOTH, false))
        assertEquals("svc data enable", PowerCommands.switch(PhoneSwitch.MOBILE_DATA, true))
        assertEquals("cmd connectivity airplane-mode disable", PowerCommands.switch(PhoneSwitch.AIRPLANE, false))
        assertTrue(PowerCommands.switch(PhoneSwitch.LOCATION, false).startsWith("cmd location set-location-enabled false"))
        assertEquals("svc nfc enable", PowerCommands.switch(PhoneSwitch.NFC, true))
        assertEquals("cmd power set-mode 1 || settings put global low_power 1", PowerCommands.switch(PhoneSwitch.BATTERY_SAVER, true))
        assertEquals("svc power reboot", PowerCommands.restart(Restart.RESTART))
        assertEquals("svc power shutdown", PowerCommands.restart(Restart.POWER_OFF))
        assertEquals("svc power reboot recovery", PowerCommands.restart(Restart.RECOVERY))
        assertEquals("svc power reboot bootloader", PowerCommands.restart(Restart.BOOTLOADER))
        assertEquals("wm density reset", PowerCommands.density(null))
        assertEquals("wm density 480", PowerCommands.density(480))
        // Far too small or big would leave the screen unusable, so it's held to a sane range.
        assertEquals("wm density ${PowerCommands.MIN_DPI}", PowerCommands.density(20))
        assertEquals("wm density ${PowerCommands.MAX_DPI}", PowerCommands.density(5000))
        assertEquals(listOf("com.a.b", "com.zorblax.game"), PowerCommands.parsePackages("package:com.zorblax.game\npackage:com.a.b\n\njunk line\npackage:com.a.b"))
    }

    @Test
    fun commandsRunWithBoundsOnTimeAndOutput() {
        val r = Proc.run(listOf("sh", "-c", "echo hi; echo oops >&2; exit 3"))
        assertEquals(3, r.code)
        assertEquals("hi\noops", r.out)
        assertEquals(Proc.TIMED_OUT, Proc.run(listOf("sh", "-c", "sleep 5"), 300).code)
        assertEquals(Proc.FAILED, Proc.run(listOf("/no/such/program")).code)
    }

    @Test
    fun shellResultsTravelAndReadBack() {
        val r = ShellResult(3, "first\nsecond")
        assertEquals(r, ShellResult.decode(r.encode()))
        assertEquals(ShellResult(0, ""), ShellResult.decode("0"))
        assertEquals(127, ShellResult.decode("not a number").code)
        assertEquals(127, ShellResult.decode(null).code)
        assertEquals("first", r.line)
        assertFalse(r.ok)
        assertTrue(ShellResult(0, "").ok)
    }

    @Test
    fun theGuardKeepsThePhonesOwnPartsSafe() {
        val shell = FakeShell(app)
        listOf("android", "com.android.systemui", "com.android.settings", context.packageName, "moe.shizuku.privileged.api", "com.google.android.gms", "bad name")
            .forEach { pkg ->
                assertTrue(pkg, Protected.isProtected(context, pkg))
                assertFalse(pkg, PowerActions.freeze(context, shell, pkg).ok)
                assertFalse(pkg, PowerActions.forceStop(context, shell, pkg).ok)
            }
        assertTrue("nothing reached the shell", shell.ran.isEmpty())
        assertTrue(PowerActions.freeze(context, shell, "com.zorblax.game").ok)
        assertTrue(PowerActions.forceStop(context, shell, "com.zorblax.game").ok)
        assertEquals(listOf("pm disable-user --user 0 com.zorblax.game", "am force-stop com.zorblax.game"), shell.ran)
    }

    @Test
    fun lockedMeansNothingIsWritten() {
        assertEquals(PowerLevel.LOCKED, Power.level(context))
        assertFalse(PhoneLook.paint(context, 0xFF22AAFF.toInt(), PhoneLook.Style.VIBRANT))
        assertFalse(PhoneLook.hideIcon(context, PhoneLook.BarIcon.ALARM, true))
        assertFalse(PhoneLook.setAnimationScale(context, 0.5f))
        assertFalse(PhoneLook.setScreen(context, PhoneLook.Screen.GRAYSCALE, true))
        assertFalse(PhoneLook.setDns(context, PhoneLook.Dns.BLOCK_ADS))
        assertNull(Settings.Secure.getString(context.contentResolver, PhoneLook.THEME))
        assertNull(Settings.Secure.getString(context.contentResolver, PhoneLook.ICONS))
        unlock()
        assertEquals(PowerLevel.SETTINGS, Power.level(context))
        Power.testShell = FakeShell(app)
        assertEquals(PowerLevel.FULL, Power.level(context))
    }

    @Test
    fun paintingKeepsThePhonesOtherChoicesAndPutsItAllBack() {
        val before = """{"android.theme.customization.font":"com.zorblax.font","android.theme.customization.color_source":"home_wallpaper"}"""
        val painted = JSONObject(PhoneLook.paintedJson(before, 0xFF22AAFF.toInt(), PhoneLook.Style.EXPRESSIVE, 42L))
        assertEquals("com.zorblax.font", painted.getString("android.theme.customization.font"))
        assertEquals("preset", painted.getString("android.theme.customization.color_source"))
        assertEquals("FF22AAFF", painted.getString("android.theme.customization.system_palette"))
        assertEquals("FF22AAFF", painted.getString("android.theme.customization.accent_color"))
        assertEquals("EXPRESSIVE", painted.getString("android.theme.customization.theme_style"))
        assertEquals(42L, painted.getLong("_applied_timestamp"))
        assertEquals(0xFF22AAFF.toInt(), PhoneLook.paintedColor(painted.toString()))
        assertNull(PhoneLook.paintedColor(before))
        // Junk in the setting doesn't stop painting.
        assertEquals("preset", JSONObject(PhoneLook.paintedJson("{not json", 0, PhoneLook.Style.TONAL, 1L)).getString("android.theme.customization.color_source"))
        val back = JSONObject(PhoneLook.wallpaperJson(painted.toString(), 43L))
        assertEquals("home_wallpaper", back.getString("android.theme.customization.color_source"))
        assertFalse(back.has("android.theme.customization.system_palette"))
        assertEquals("com.zorblax.font", back.getString("android.theme.customization.font"))

        unlock()
        val cr = context.contentResolver
        Settings.Secure.putString(cr, PhoneLook.THEME, before)
        assertTrue(PhoneLook.paint(context, 0xFF22AAFF.toInt(), PhoneLook.Style.VIBRANT))
        assertEquals(0xFF22AAFF.toInt(), PhoneLook.paintedColor(Settings.Secure.getString(cr, PhoneLook.THEME)))
        assertEquals(before, Prefs(context).phoneColorsBefore)
        // A second paint (a new world) doesn't overwrite what the phone had first.
        assertTrue(PhoneLook.paint(context, 0xFFFF5500.toInt(), PhoneLook.Style.VIBRANT))
        assertEquals(before, Prefs(context).phoneColorsBefore)
        assertTrue(PhoneLook.unpaint(context))
        val restored = JSONObject(Settings.Secure.getString(cr, PhoneLook.THEME))
        assertEquals("home_wallpaper", restored.getString("android.theme.customization.color_source"))
        assertEquals("com.zorblax.font", restored.getString("android.theme.customization.font"))
        assertTrue("a fresh stamp so System UI applies it", restored.has("_applied_timestamp"))
        assertNull(Prefs(context).phoneColorsBefore)
    }

    @Test
    fun statusBarIconsHideAndComeBack() {
        // Never written: System UI already hides rotate and headset, so those stay hidden.
        assertEquals("rotate,headset,alarm_clock", PhoneLook.iconList(null, "alarm_clock", true))
        assertEquals("zen", PhoneLook.iconList("zen,alarm_clock", "alarm_clock", false))
        assertEquals("zen,alarm_clock", PhoneLook.iconList("zen,alarm_clock", "alarm_clock", true))
        unlock()
        assertTrue(PhoneLook.hideIcon(context, PhoneLook.BarIcon.ALARM, true))
        assertTrue(PhoneLook.hideIcon(context, PhoneLook.BarIcon.VPN, true))
        assertEquals(setOf(PhoneLook.BarIcon.ALARM, PhoneLook.BarIcon.VPN, PhoneLook.BarIcon.ROTATE, PhoneLook.BarIcon.HEADSET), PhoneLook.hiddenIcons(context))
        assertTrue(PhoneLook.hideIcon(context, PhoneLook.BarIcon.ALARM, false))
        assertFalse(PhoneLook.BarIcon.ALARM in PhoneLook.hiddenIcons(context))
    }

    @Test
    fun motionScreenAndDnsLandInTheRightSettings() {
        unlock()
        val cr = context.contentResolver
        assertTrue(PhoneLook.setAnimationScale(context, 0.5f))
        listOf(Settings.Global.WINDOW_ANIMATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.ANIMATOR_DURATION_SCALE)
            .forEach { assertEquals(it, 0.5f, Settings.Global.getFloat(cr, it), 0.001f) }
        assertEquals(0.5f, PhoneLook.animationScale(context), 0.001f)

        assertFalse(PhoneLook.screen(context, PhoneLook.Screen.GRAYSCALE))
        assertTrue(PhoneLook.setScreen(context, PhoneLook.Screen.GRAYSCALE, true))
        assertEquals(1, Settings.Secure.getInt(cr, "accessibility_display_daltonizer_enabled"))
        assertEquals(0, Settings.Secure.getInt(cr, "accessibility_display_daltonizer"))
        assertTrue(PhoneLook.screen(context, PhoneLook.Screen.GRAYSCALE))
        assertTrue(PhoneLook.setScreen(context, PhoneLook.Screen.STAY_AWAKE, true))
        assertEquals(7, Settings.Global.getInt(cr, Settings.Global.STAY_ON_WHILE_PLUGGED_IN))
        assertTrue("pop-ups are on until turned off", PhoneLook.screen(context, PhoneLook.Screen.POP_UPS))
        assertTrue(PhoneLook.setScreen(context, PhoneLook.Screen.POP_UPS, false))
        assertFalse(PhoneLook.screen(context, PhoneLook.Screen.POP_UPS))
        PhoneLook.Screen.entries.forEach { s ->
            assertTrue(PhoneLook.setScreen(context, s, true))
            assertTrue(s.name, PhoneLook.screen(context, s))
            assertTrue(PhoneLook.setScreen(context, s, false))
            assertFalse(s.name, PhoneLook.screen(context, s))
        }

        assertEquals(PhoneLook.Dns.AUTO, PhoneLook.dns(context))
        assertTrue(PhoneLook.setDns(context, PhoneLook.Dns.BLOCK_ADS))
        assertEquals("hostname", Settings.Global.getString(cr, "private_dns_mode"))
        assertEquals("dns.adguard-dns.com", Settings.Global.getString(cr, "private_dns_specifier"))
        assertEquals(PhoneLook.Dns.BLOCK_ADS, PhoneLook.dns(context))
        assertTrue(PhoneLook.setDns(context, PhoneLook.Dns.OFF))
        assertEquals(PhoneLook.Dns.OFF, PhoneLook.dns(context))
        Settings.Global.putString(cr, "private_dns_mode", "hostname")
        Settings.Global.putString(cr, "private_dns_specifier", "dns.zorblax.example")
        assertNull("a server Aether doesn't list", PhoneLook.dns(context))
    }

    @Test
    fun servicesAreAddedBesideTheOnesAlreadyOn() {
        assertEquals("a/.B", PhoneLook.withService(null, "a/.B"))
        assertEquals("x/.Y:a/.B", PhoneLook.withService("x/.Y", "a/.B"))
        // Long and short forms are the same component; it isn't added twice.
        assertEquals("x/.Y:a/a.B", PhoneLook.withService("x/.Y:a/a.B", "a/.B"))
        assertEquals("a/.B", PhoneLook.withService("::a/.B:", "a/.B"))
    }

    @Test
    fun oneTapSetupTurnsEverythingOn() {
        val shell = FakeShell(app)
        val done = PowerActions.setup(context, shell)
        assertEquals(SetupStep.entries.toList(), done.map { it.first })
        assertTrue(done.toString(), done.all { it.second })
        assertTrue(Power.canWriteSecure(context))
        val pkg = context.packageName
        assertEquals("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS", shell.ran.first())
        assertTrue(shell.ran.contains("cmd notification allow_listener $pkg/.system.NotificationListener"))
        assertTrue(shell.ran.contains("appops set $pkg GET_USAGE_STATS allow"))
        assertTrue(shell.ran.contains("appops set $pkg WRITE_SETTINGS allow"))
        assertTrue(shell.ran.contains("cmd notification allow_dnd $pkg"))
        assertTrue(shell.ran.contains("ime enable $pkg/.system.ChromeKeysService"))
        val cr = context.contentResolver
        assertTrue(Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).contains("$pkg/.system.AetherAccessService"))
        assertEquals(1, Settings.Secure.getInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED))

        // A step the phone refuses shows as not done, and the rest still run.
        locked()
        val stubborn = FakeShell(app) { if (it.startsWith("appops")) ShellResult(255, "Security exception") else ShellResult(0, "") }
        val partly = PowerActions.setup(context, stubborn).toMap()
        assertFalse(partly.getValue(SetupStep.USAGE))
        assertFalse(partly.getValue(SetupStep.WRITE_SETTINGS))
        assertTrue(partly.getValue(SetupStep.KEYBOARD))
    }

    @Test
    fun radioTilesSayWhatPowerModeCanFlip() {
        assertEquals("Tap for networks", tileState(OsTile.WIFI, DeviceStatus(), false).detail)
        assertEquals("Off", tileState(OsTile.WIFI, DeviceStatus(wifi = false, power = true), false).detail)
        assertEquals("On", tileState(OsTile.WIFI, DeviceStatus(wifi = true), false).detail)
        assertTrue("on, though not connected", tileState(OsTile.WIFI, DeviceStatus(wifi = true), false).on)
        assertEquals("Connected", tileState(OsTile.WIFI, DeviceStatus(net = Net.WIFI, wifi = true), false).detail)
        assertEquals("Data off", tileState(OsTile.INTERNET, DeviceStatus(mobileData = false, power = true), false).detail)
        assertEquals("Wi-Fi", tileState(OsTile.INTERNET, DeviceStatus(net = Net.WIFI, mobileData = false, power = true), false).detail)
        assertEquals("Offline", tileState(OsTile.INTERNET, DeviceStatus(mobileData = false), false).detail)
    }

    @Test
    fun powerTilesFollowThePhoneAndSayWhenTheyNeedPower() {
        for (tile in listOf(OsTile.NIGHT_LIGHT, OsTile.GRAYSCALE, OsTile.BLOCK_ADS)) {
            assertEquals("$tile", "Needs Power", tileState(tile, DeviceStatus(), false).detail)
        }
        assertEquals("Off", tileState(OsTile.NIGHT_LIGHT, DeviceStatus(secure = true), false).detail)
        val bedtime = tileState(OsTile.BEDTIME, DeviceStatus(bedtime = true, bedtimeNote = "Until 7:00 AM"), false)
        assertTrue(bedtime.on)
        assertEquals("Until 7:00 AM", bedtime.detail)

        // The status reads what the phone really has.
        unlock()
        assertTrue(OsControls.read(context).secure)
        assertFalse(OsControls.read(context).nightLight)
        PhoneLook.setScreen(context, PhoneLook.Screen.NIGHT_LIGHT, true)
        PhoneLook.setScreen(context, PhoneLook.Screen.GRAYSCALE, true)
        PhoneLook.setDns(context, PhoneLook.Dns.BLOCK_ADS)
        val s = OsControls.read(context)
        assertTrue(s.nightLight)
        assertTrue(s.grayscale)
        assertTrue(s.blockAds)
        val tile = tileState(OsTile.BLOCK_ADS, s, false)
        assertTrue(tile.on)
        assertEquals("On", tile.detail)
    }

    @Test
    fun snapshotsPutBackExactlyWhatWasThere() {
        unlock()
        Settings.Secure.putInt(context.contentResolver, "accessibility_display_daltonizer", 12)
        Settings.Secure.putInt(context.contentResolver, "accessibility_display_daltonizer_enabled", 1)
        Settings.Global.putInt(context.contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 2)
        val gray = PhoneLook.snapshot(context, PhoneLook.Screen.GRAYSCALE)
        val awake = PhoneLook.snapshot(context, PhoneLook.Screen.STAY_AWAKE)
        assertEquals("1/12", gray)
        PhoneLook.setScreen(context, PhoneLook.Screen.GRAYSCALE, true)
        PhoneLook.setScreen(context, PhoneLook.Screen.STAY_AWAKE, false)
        assertTrue(PhoneLook.restore(context, PhoneLook.Screen.GRAYSCALE, gray))
        assertTrue(PhoneLook.restore(context, PhoneLook.Screen.STAY_AWAKE, awake))
        assertEquals(12, Settings.Secure.getInt(context.contentResolver, "accessibility_display_daltonizer", -1))
        assertEquals(1, Settings.Secure.getInt(context.contentResolver, "accessibility_display_daltonizer_enabled", -1))
        assertEquals(2, Settings.Global.getInt(context.contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, -1))
        assertFalse(PhoneLook.restore(context, PhoneLook.Screen.NIGHT_LIGHT, "junk"))
    }

    @Test
    fun wirelessDebuggingNeedsTheUnlock() {
        assertFalse(PhoneLook.setWirelessDebugging(context, true))
        assertFalse(PhoneLook.wirelessDebugging(context))
        unlock()
        assertTrue(PhoneLook.setWirelessDebugging(context, true))
        assertTrue(PhoneLook.wirelessDebugging(context))
        assertEquals(1, Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0))
    }

    @Test
    fun hiddenSettingsAreReadThroughTheShellOffTheMainThread() {
        val shell = FakeShell(app) { cmd ->
            when (cmd) {
                "settings get secure night_display_activated" -> ShellResult(0, "1\n")
                else -> ShellResult(0, "null\n")
            }
        }
        Power.testShell = shell
        // The main thread never waits on the shell.
        assertNull(PhoneLook.shellRead(context, "secure", "night_display_activated"))
        assertTrue(shell.ran.isEmpty())
        var read: String? = null
        var missing: String? = "unset"
        var odd: String? = "unset"
        val worker = Thread {
            read = PhoneLook.shellRead(context, "secure", "night_display_activated")
            missing = PhoneLook.shellRead(context, "global", "zorblax_setting")
            odd = PhoneLook.shellRead(context, "secure", "x; reboot")
        }
        worker.start()
        worker.join()
        val again = Thread { PhoneLook.shellRead(context, "secure", "night_display_activated") }
        again.start()
        again.join()
        assertEquals("1", read)
        assertNull("the shell's null is no value", missing)
        assertNull("a key that isn't one never reaches the shell", odd)
        assertEquals(listOf("settings get secure night_display_activated", "settings get global zorblax_setting"), shell.ran)
    }
}
