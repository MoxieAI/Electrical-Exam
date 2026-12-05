# Aether: a liquid-chrome Android launcher

"Aether" is a placeholder name; see [IDEAS.md](IDEAS.md) for naming notes. This is a
working Android home-screen app built from the *Chrome Launcher* idea book and the AURUM
liquid-chrome board.

| Home (Liquid Chrome) | Swiping to the layers | Layer 1 | Swipe left: opens your app |
|---|---|---|---|
| ![](docs/home-liquid-chrome.jpg) | ![](docs/layers-mid-swipe.jpg) | ![](docs/layer-1.jpg) | ![](docs/swipe-to-open.jpg) |

| Drawer: grid | Drawer: cover flow | Drawer: jukebox wheel | Sliding the A–Z rail |
|---|---|---|---|
| ![](docs/drawer.jpg) | ![](docs/cover-flow.jpg) | ![](docs/jukebox-wheel.jpg) | ![](docs/alphabet-rail.jpg) |

| Living icons | Notification weather | Combo fever | Clock fonts |
|---|---|---|---|
| ![](docs/living-icons.jpg) | ![](docs/notification-storm.jpg) | ![](docs/combo-fever.jpg) | ![](docs/settings-fonts.jpg) |

| Drip Gold | Holo Y2K | Toxic Drip | Ice Chrome |
|---|---|---|---|
| ![](docs/preset-drip-gold.jpg) | ![](docs/preset-holo-y2k.jpg) | ![](docs/preset-toxic-drip.jpg) | ![](docs/preset-ice-chrome.jpg) |

| Bubblegum | Molten | Rose Gold | Volt |
|---|---|---|---|
| ![](docs/preset-bubblegum.jpg) | ![](docs/preset-molten.jpg) | ![](docs/preset-rose-gold.jpg) | ![](docs/preset-volt.jpg) |

| Tap: chrome drops | Long-press menu | Drip jumps when tapped | Drip, thrown |
|---|---|---|---|
| ![](docs/tap-chrome-drops.jpg) | ![](docs/quick-actions.jpg) | ![](docs/buddy-jump.jpg) | ![](docs/buddy-thrown.jpg) |

| Galaxy Brain | RGB Gamer | Laser Show | Angel |
|---|---|---|---|
| ![](docs/preset-galaxy-brain.jpg) | ![](docs/preset-rgb-gamer.jpg) | ![](docs/preset-laser-show.jpg) | ![](docs/preset-angel.jpg) |

| Lava Lamp | Cyber Plasma | Icon studio: hexagon, halo, lightning, Saturn | Original icons + RGB rim, glitter, crown |
|---|---|---|---|
| ![](docs/preset-lava-lamp.jpg) | ![](docs/preset-cyber-plasma.jpg) | ![](docs/icon-studio.jpg) | ![](docs/original-icons-fx.jpg) |

| Clock styles | Dock styles | Volt pack: charging | Volt pack: release |
|---|---|---|---|
| ![](docs/clock-styles.jpg) | ![](docs/dock-styles.jpg) | ![](docs/pack-charging.jpg) | ![](docs/pack-strike.jpg) |

| New app: comet | VIP texts "congrats" | Focus puddle | Chrome Keys keyboard |
|---|---|---|---|
| ![](docs/install-comet.jpg) | ![](docs/vip-message.jpg) | ![](docs/focus-puddle.jpg) | ![](docs/chrome-keys.jpg) |

| Nightstand | Drawer: list | Drawer: orbit | Settings: packs and dock |
|---|---|---|---|
| ![](docs/nightstand.jpg) | ![](docs/drawer-list.jpg) | ![](docs/drawer-orbit.jpg) | ![](docs/settings-packs.jpg) |

| 12 buddies and 7 art styles | Settings: reactions and buddy |
|---|---|
| ![](docs/buddies.jpg) | ![](docs/settings-buddy.jpg) |

These screenshots come from the real UI running in the JVM screenshot tests with stand-in
apps. On a phone, your own apps' icons appear. The test renderer draws color fonts such as
Honk (the Molten clock) without their color layers; phones on Android 13+ show them in
full color.

## What's in it

### New in 0.3: the Blueprint

**Icon studio.** Every part of an icon is a separate choice, and they stack.
- **19 materials:** Liquid Chrome, Drip Gold, Holo, Toxic, Ice, Obsidian, Bubblegum,
  Molten, Rose Gold, Volt, Galaxy (a nebula with twinkling stars inside the glyph), RGB
  (a rolling rainbow), Laser, Glitter, Plasma, Lava, Pearl, Carbon fiber, or your
  original icons.
- **10 tile shapes:** squircle, circle, soft, sharp, blob, pill, hexagon, drop, diamond,
  or no tile at all (a floating glyph).
- **24 stackable effects:** halo, RGB rim, lightning, glitter, stardust, galaxy swirl,
  laser scan, laser trace, Saturn ring, sonar pulse, shine sweep, hologram, bubbles,
  frost, scanlines, embers, fire, smoke, rain on glass, cracked glass, hearts, crown, 3D
  depth and snow cap. Turn on as many as you like.
- **16 motions:** wave, float, breathe, wobble, orbit, jelly, bounce, swing, spin,
  glitch, melt, heartbeat, shake, tilt, dance, or still.
- **Labels:** match the material, plain, chrome, neon, rainbow or bold caps, in three
  sizes.
- **Mood dial:** one slider from Zen to Chaos that scales how far everything moves and
  how big every tap goes.
- **Per-app style:** long-press an app → **Style** to give that one app its own
  material, with a live preview.
- **Use shine:** apps you open a lot polish up and gleam; ones you haven't touched in
  three weeks tarnish.
- **Gravity:** tilt the phone and the icons slide, like they sit in liquid.

**Click packs.** 14 themed rigs fill every touch slot at once (tap, double-tap,
hold-and-release, trail, crit and a cursor under your finger), each with its own
vibrations: Crown Rig, Night Bunny, Liquid Chrome, Volt, Bubblegum, Frost, Molten, Holo
Y2K, Cartoon, Meme, Job Site, Cosmic, Luxury and Physics.
- **Hold to charge:** hold anywhere and a charge ring fills; let go for the pack's big
  move (a lightning strike, a lava eruption, a bubble burst...).
- **Pinch:** in for the drawer, out for settings.
- 18 tap styles on their own, now including coins, petals, pixels, lightning, diamonds,
  music notes, portals and POW!

**The world.**
- **16 backgrounds,** including Galaxy, Liquid chrome pool, Warp speed, Lava lamp, RGB
  wave and Matrix code.
- **18 screen overlays,** including stardust, fireflies, petals, lasers, lightning, code
  rain, hearts, aurora curtains, meteors, film grain, confetti and RGB glow.
- **13 clock styles:** roll, chrome sweep, drip-in, neon flicker, jelly, split-flap,
  rainbow wave, glitch, 3D extrude (it swings as you tilt), kinetic bounce, fire, ice and
  typewriter. The colon can drip like a faucet.
- **5 docks:** glass bar, chrome pill, floating (icons bob over their shadows),
  invisible, or melting (drips hang off it and fall).
- **5 drawers:** grid, cover flow, jukebox wheel, list, and orbit (apps on a tilted
  ring).
- **16 presets,** adding Galaxy Brain, RGB Gamer, Laser Show, Angel, Lava Lamp and Cyber
  Plasma. **Surprise me** rolls a random look.

**It feels the phone.** With phone reactions on:
- Plug in: a bolt runs up from the port. 100%: fireworks. Battery at 15%: the chrome
  dulls.
- Unlock: chrome curtains open. Unlocking between 1 and 4 am: the moon tells you to
  sleep.
- New app: a comet carries it in. Uninstalled: a little tombstone.
- Airplane mode, headphones in and out, and a hard shake (everything tumbles).

**Notifications that know who it is.**
- **VIPs:** add a name as it shows in your messages, pick a color and an effect, and
  their texts set it off in their color.
- **Keyword reactions:** "congrats" throws confetti, "lol" gets a laugh, "love you"
  hearts, "goodnight" stardust, "asap" lightning, and so on.
- Aether checks the title and text in memory, the moment a notification arrives. Nothing
  from a message is saved or sent anywhere.

**Vibe from the song.** While music plays, the sky takes the album art's color, a
now-playing chip with a little equalizer sits under the clock (tap it to open the
player), and your buddy dances. Uses the same notification access.

**Focus puddle.** Long-press a distracting app → **Focus puddle**. Start focus (25, 50 or
90 minutes) in settings: those apps melt into a puddle of metal above the dock, with a
countdown. Tapping a melted app just reminds you; long-press → Open still gets you in.
Hold the puddle to end focus early.

**12 buddies in 7 art styles.** Drip, Volt (sparks), Merc (orbiting mercury beads),
Glitchy (RGB tears), Lil Crown, Bubbs (blows bubbles), Luna (shows tonight's real moon
phase), Rock (a pet rock with a sprout), Kit (a tail per unread notification), Boba (a
pearl per 10% battery), Benny (a breaker panel that trips when poked) and Night Bunny
(our own goth-cute bunny). Draw them as chrome 3D, flat, pixel, neon, sketch, clay or
holo.

**Chrome Keys, the keyboard.** A real Android keyboard in your launcher's material and
font: chrome key caps, your tap effect on every press, a number row, symbols, shift and
caps lock, hold-to-delete, drag the space bar to move the cursor, and your buddy living on
the space bar (it hops with each key and lights up at words like "love" or "congrats").
It never reacts in password fields and remembers nothing. Turn it on from settings →
**Beyond the home screen**.

**Nightstand.** Android's screen saver while the phone charges: a dim night sky, your
clock, tonight's moon, your next alarm, a charge ring and your buddy asleep on a shelf.
Everything drifts a few pixels each minute so nothing burns in. Pick **Aether
Nightstand** under Settings → Display → Screen saver (settings has a shortcut).

**Share codes, version 3.** The code now carries the whole icon studio, click pack,
dock, mood and buddy too. Codes from versions 1 and 2 still work.

### From earlier versions

**It is your home screen.**
- The first time you open it, Aether asks Android to make it your home app. Android
  always shows its own confirmation for this, so it takes one tap: no app can make itself
  the launcher silently. After that, Home, unlocking and boot all land in Aether.
- If you say no, a button on the home screen asks again. Settings → Apps → Default apps →
  Home app switches back at any time.

**Layers to the left.**
- Swipe right from the home screen to reach up to five layers of apps (three by default,
  set in settings). Each layer is filled with a starting group (people, play, the rest)
  that you can change.
- Pages slide like stacked glass: the one leaving tips back and dims. Dots at the bottom
  show where you are, with a little house for home, and a chrome pill flows between them.
- Long-press an app → **Move page** sends it to the next layer; **Pin** adds it to the
  layer you're on. Home always brings you back to the main page.

**Swipe left to open your app.**
- Long-press any app → **Swipe app** to choose it. From the home screen, pull left: a
  chrome bulge carrying the app swells out of the right edge and lights up (with a tick)
  once letting go will open it.
- With no app chosen, the bulge tells you how to pick one.

**App drawer layouts.** The layout button next to search cycles through three:
- **Grid:** the classic four columns.
- **Cover flow:** big glass cards slide past in 3D with reflections underneath, like
  album covers in a music app. Each card shows what the app does (see living icons
  below) instead of a record. Tap the middle card to open it, a side card to bring it
  forward, or flick to coast through them with a tick at each app.
- **Jukebox wheel:** a 3D drum of apps that spins past a glowing window, with the
  selected app's card beside it.
- **A–Z rail:** on the right of every layout. Slide your finger down it: letters swell
  under your finger, a chrome droplet shows the letter, and the list jumps there.

**Living icons.** Turn this on in settings and each icon becomes a tiny animation of what
the app does instead of a still logo. The camera's shutter opens and flashes, music
shows dancing EQ bars, messages type with bouncing dots, the phone rings, maps drops a
pin, the clock's hands sweep, the calendar flips a page, weather rains under a cloud, and
so on: 20 kinds in all. Aether recognizes the kind from the app's name, package and Play
Store category. Apps it can't place keep their chrome glyph.

**Notification weather and drip badges.**
- With notification access on, the sky reflects what's waiting: clear when you're caught
  up, clouds with a few, rain with more, and a thunderstorm past twenty. Clearing them all
  brings out a rainbow. A pool of liquid metal at the bottom rises with the count.
- Apps with notifications get a wobbling chrome droplet with the count on their corner.
- For the weather and badges Aether only counts notifications per app. Reactions (VIPs
  and keywords, above) check the text in memory and keep nothing; switch them off in
  settings and Aether never looks at it.

**Clock and text fonts.**
- 13 clock fonts. Four are "living": Climate Crisis melts as your battery drains, Tilt
  Prism turns as you tilt the phone, Unbounded gets bolder while charging, and Honk slowly
  morphs. Workbench glows while charging.
- 11 text fonts for labels and settings.

**More touch.**
- **Crits and combos:** every so often a tap crits with a bigger burst, and fast taps
  build a combo counter up to FEVER.
- **Rich haptics:** each burst gets its own vibration.
- **Screen overlays:** glitter fall, chrome rain, snow, bubbles, embers or scanlines.
- Drip cheers when you plug in the charger.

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
  the other bursts are Sparks, Ripple, Confetti, Stardust, Bubbles, Snowflakes, Embers
  and Hearts.
- **Finger trails** as you swipe.
- **Home button** while already on the home screen: a shockwave that makes every icon
  hop.

**Presets (one tap).** Liquid Chrome, Drip Gold, Holo Y2K, Bubblegum, Toxic Drip, Ice
Chrome, Obsidian, Molten, Rose Gold and Volt.

**Share codes.** The whole look (material, background, fonts, clock style, effects and
overlays) fits in a short code that starts with `DRIP-`. Copy it, send it, and the other
person pastes it in settings. The format tolerates lower case, missing dashes and O typed
for 0, and a checksum rejects typos. Codes from the first version still work. Your layers,
swipe app and drawer layout are yours: pasting a code doesn't change them.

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
- Swipe down for notifications. Long-press empty space for settings. Two fingers on empty
  space call Drip over.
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

Open Aether once and accept Android's prompt to make it your home app (or press Home and
choose **Aether**). Settings → Apps → Default apps → Home app switches back at any time.

To get the notification weather and drip badges, open settings → **Notifications** →
**Allow notification access** and switch Aether on.

The minimum version is Android 8.0 (API 26). Glyph extraction works best on Android 13+,
where apps ship monochrome icons.

## Screenshot tests

```bash
./gradlew testDebugUnitTest
```

The tests run the real launcher UI on the JVM (Robolectric with native graphics) with 24
stand-in apps. They drive real gestures: taps, swipes through the layers, the pull that
opens the swipe app, flicking the cover flow, sliding the A–Z rail, long-presses and
throwing Drip. They save screenshots to `app/build/screenshots/`. Unit tests also cover
share codes (every icon effect, pack, dock and buddy round-trips; old-format codes and
typo detection), keyword matching, the keyboard (typing and delete) and the focus
puddle (a melted app won't open with a tap).

## Code map

| Path | What |
|---|---|
| `ui/LauncherScreen.kt` | Root: layers, gestures, overlays, wiring |
| `ui/home/HomePager.kt` | Swiping between layers, page dots, the swipe-to-open bulge |
| `ui/drawer/Carousels.kt` | Cover flow, jukebox wheel and app cards |
| `ui/drawer/AlphabetRail.kt` | The A–Z rail |
| `ui/components/AppScene.kt` | Living icons: an animated scene for each kind of app |
| `ui/fx/NotificationWeather.kt` | Notification weather and drip badges |
| `system/Notifications.kt` | Counting notifications per app, VIP and keyword reactions |
| `ui/components/ChromeTile.kt` | Chrome material rendering, drips, sparkles |
| `ui/components/AppIcon.kt` | Icon motion, press feel, shockwave hop |
| `ui/buddy/DripBuddy.kt` | The buddies: behavior, physics, species and art styles |
| `ui/components/IconFx.kt` | Tile shapes and the stackable icon effects |
| `ui/overlay/AppStylePicker.kt` | Per-app material |
| `ui/drawer/MoreLayouts.kt` | List and orbit drawers |
| `ui/home/Dock.kt`, `ui/home/ClockWidget.kt` | Dock styles, clock styles |
| `ui/home/FocusPuddle.kt`, `ui/home/NowPlayingChip.kt` | Focus puddle, now playing |
| `ui/fx/ScreenOverlay.kt` | Screen overlays |
| `system/PhoneEvents.kt` | Charger, battery, unlock, airplane, headphones, shake |
| `system/NowPlaying.kt` | The song playing and its album color |
| `ui/keyboard/ChromeKeyboard.kt`, `system/ChromeKeysService.kt` | Chrome Keys |
| `ui/nightstand/Nightstand.kt`, `system/NightstandDream.kt` | Nightstand |
| `ui/fx/TouchFx.kt` | Particle system: tap styles, click packs, whole-screen moments |
| `ui/fx/DynamicBackground.kt` | Animated sky |
| `ui/theme/Materials.kt` | The metals |
| `data/Settings.kt`, `data/SetupCode.kt` | Options, presets, share codes |
| `data/AppRepository.kt` | Loading apps, glyphs, accent colors and starting layers |
| `data/AppKind.kt` | Guessing what kind of app each one is |

All animation runs from one shared frame clock that is read only in draw and layer
lambdas, so animating never recomposes the UI.

## Not done yet

- Dragging icons to rearrange them; for now, Pin and Move page place apps.
- Widgets, folders, icon packs and hidden apps.
- From the Blueprint, not built: the other 75 of the 87 buddies, the remaining 13 art
  styles and Rive animation; buddy needs, free will, adventures and visits; social
  features; the AI studio guide ("Hey Drip, make it toxic"); custom sounds; live
  wallpaper and home-screen widgets; real weather; the beat of the song (Android only
  shares audio with apps that can record it, so the dance runs at a fixed tempo).
- Tested on the JVM only so far, not yet on a physical phone.
