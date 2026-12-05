# Aether: a liquid-chrome Android launcher

"Aether" is a placeholder name; see [IDEAS.md](IDEAS.md) for naming notes. This is a
working Android home-screen app built from the *Chrome Launcher* idea book and the AURUM
liquid-chrome board.

| Home (Liquid Chrome) | Tap: chrome drops | App drawer | Settings |
|---|---|---|---|
| ![](docs/home-liquid-chrome.jpg) | ![](docs/tap-chrome-drops.jpg) | ![](docs/drawer.jpg) | ![](docs/settings.jpg) |

| Drip Gold | Holo Y2K | Toxic Drip | Ice Chrome |
|---|---|---|---|
| ![](docs/preset-drip-gold.jpg) | ![](docs/preset-holo-y2k.jpg) | ![](docs/preset-toxic-drip.jpg) | ![](docs/preset-ice-chrome.jpg) |

| Long-press menu | Drip jumps when tapped | Drip, thrown |
|---|---|---|
| ![](docs/quick-actions.jpg) | ![](docs/buddy-jump.jpg) | ![](docs/buddy-thrown.jpg) |

These screenshots come from the real UI running in the JVM screenshot tests with stand-in
apps. On a phone, your own apps' icons appear.

## What's in it

**Materials (animated icons).** Each app's glyph is poured in metal on a dark glass tile
with a neon rim in the app's own color. The glyph comes from the adaptive icon's
monochrome layer (Android 13+) or its foreground layer. The metal's dark "horizon band"
rolls slowly over time and follows the tilt of the phone, which is what makes it read as
liquid. There are six materials: Liquid Chrome, Drip Gold, Holo (iridescent rims), Toxic,
Ice and Obsidian. You can also switch back to your original icons, which get a rotating
glow ring.
- Apps without a usable glyph get their real icon framed in the tile, so the screen still
  matches.
- Idle motions: wave (ripples across the grid), float, breathe, wobble, orbit, jelly or
  still.

**Overlays.**
- **Drips:** metal runs off the tiles and drops fall.
- **Sparkles:** four-point stars twinkle on the tiles.
- **Neon bloom.**

**Click effects.**
- **Icon press:** squash on press and a springy overshoot on release, with haptics.
- **Any tap:** a burst. **Chrome drops** are beads of liquid metal inside a liquid ring;
  the other bursts are Sparks, Ripple, Confetti and Stardust.
- **Finger trails** as you swipe.
- **Home button** while already on the home screen: a shockwave that makes every icon
  hop.

**Presets (one tap).** Liquid Chrome, Drip Gold, Holo Y2K, Toxic Drip, Ice Chrome and
Obsidian.

**Share codes.** The whole look fits in a code like `DRIP-XXXX-XXXX-XX`. Copy it, send
it, and the other person pastes it in settings. The format tolerates lower case, missing
dashes and O typed for 0, and a checksum rejects typos.

**Drip, the buddy.** A chrome droplet with a face that lives on your dock.
- **Idle:** blinks, breathes and looks at your taps.
- **Moves:** hops along the dock or melts into a puddle and reforms somewhere else.
- **Tap it:** it jumps. Three quick taps make it flip.
- **Pick it up and throw it:** it bounces off the screen edges and splashes chrome when
  it lands.
- **Shockwave:** startled by the Home-button shockwave.
- **Sleep:** naps at night or on low battery (with Zzz).
- **Charging:** chrome drips run down its side.

Drip follows the idea book's guardrails:
- It hops out of the way of taps that land right next to it.
- Only its round body takes touches, and the home grid leaves it room, so it never covers an app.
- It stays put (no wandering) when the system's animations are turned off.
- It has no guilt mechanics.

You can turn it off in settings.

**Dynamic home screen.**
- **Backgrounds:** Graphite (the AURUM charcoal), Time of day (dawn → day → sunset →
  night), Aurora, Sunset, Ocean, Neon, or your own wallpaper.
- **Animated sky:** drifting glows, twinkling stars and shooting stars, with tilt
  parallax.
- **Clock:** digits roll individually.

**Launcher basics.**
- Home screen: pinned apps, a dock that magnifies under your finger, and an animated
  long-press menu (Open, Pin, Dock, App info, Uninstall, plus the app's own shortcuts).
- App drawer: swipe up, with search. It blurs the home screen behind it.
- Swipe down for notifications. Long-press empty space for settings.
- Work profile apps are included, and the app list updates live as apps are installed or
  removed.

## Build and install

You need Android Studio (a version that supports Android Gradle Plugin 9.5) or the
command line with JDK 17+ and the Android SDK. The SDK must include platform
`android-37.2`, because Compose requires compileSdk 37.1 or newer.

```bash
cd android-launcher
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then press Home and choose **Aether**, or open the app and tap **Make Aether your home
screen**. Settings → Apps → Default apps → Home app switches back at any time.

The minimum version is Android 8.0 (API 26). Glyph extraction works best on Android 13+,
where apps ship monochrome icons.

## Screenshot tests

```bash
./gradlew testDebugUnitTest
```

The tests run the real launcher UI on the JVM (Robolectric with native graphics) with 24
stand-in apps. They drive real gestures: taps, swipes, long-presses, and throwing Drip.
They save screenshots to `app/build/screenshots/`. Unit tests also cover share-code
encoding.

## Code map

| Path | What |
|---|---|
| `ui/LauncherScreen.kt` | Root: layers, gestures, overlays, wiring |
| `ui/components/ChromeTile.kt` | Chrome material rendering, drips, sparkles |
| `ui/components/AppIcon.kt` | Icon motion, press feel, shockwave hop |
| `ui/buddy/DripBuddy.kt` | Drip: behavior, physics and drawing |
| `ui/fx/TouchFx.kt` | Particle system for click effects |
| `ui/fx/DynamicBackground.kt` | Animated sky |
| `ui/theme/Materials.kt` | The metals |
| `data/Settings.kt`, `data/SetupCode.kt` | Options, presets, share codes |
| `data/AppRepository.kt` | Loading apps, glyphs and accent colors |

All animation runs from one shared frame clock that is read only in draw and layer
lambdas, so animating never recomposes the UI.

## Not done yet

- Clock fonts and text animation (from the MVP list).
- The other 4 presets from the idea book, and more buddies.
- Notification badges, widgets, folders, icon packs and hidden apps.
- Tested on the JVM only so far, not yet on a physical phone.
