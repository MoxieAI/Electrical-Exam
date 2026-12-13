# Brainstorm, round 2

These ideas build on your *Chrome Launcher* idea book; I left out what it already covers.
Each one is rated by how hard it is to build on top of this code.

## Status: what's built (version 0.15.1)

New in 0.15.1, other ways to say it:
- **Done:**
  - After a word, other ways to say it in the strip (hello: hi, hey, greetings…); tap to
    swap, tap your word to go back; punctuation, capitals and letter styles carry over.
  - Everyday first, Fancier first (advanced words lead) or Off, in the keyboard's settings.
  - About 1,170 words: the common ones chosen by hand, the rest from WordNet (adjectives and
    adverbs in their main sense), all on the phone.
- **Next, if wanted:**
  - Ways for the word being typed too, and for words you tap on in the text.
  - Phrases ("a lot of" → many, plenty of).

New in 0.15.0, GIFs from the internet, typing like the phone keyboard, and cards that move:
- **Done:**
  - GIFs from Tenor or GIPHY with your own key (pasted on the keyboard, kept on the phone,
    out of backups): trending, everyday searches, search, paging, credit, send.
  - Keys sized to the screen like the phone keyboard (from the shorter side, 411dp baseline).
  - Slide left from delete to delete whole words; emoji suggestions in the strip; pinned clips.
  - Notification cards: color (the app's own too), see-through, text size, icon; seven
    entrances, six idle motions, six exit effects drawn from a picture of the card, plus
    glow, tilt, fading with age and a shine on arrival; a live preview in Settings.
- **Next, if wanted:**
  - Stickers from the internet (Tenor and GIPHY have them too).
  - Group notifications by app, with a stack that fans out.


New in 0.14.1, the keyboard checked against the phone keyboard's screenshots:
- **Done:**
  - Tools lined up over the first and last keys, at the phone keyboard's size; a smaller mic circle.
  - Emoji, GIFs, stickers and emoticons stand about 106dp taller than the keys, held upright.
  - Slimmer panel bars (32dp buttons and pills) and closer emoji rows.
- **Next, if wanted:**
  - Emoji mixing (two emoji into one sticker), drawn on the phone.

New in 0.14, the phone keyboard's layout and everything around it:
- **Done:**
  - Fixed the notification center crash (a negative list index) everywhere the pattern
    appeared, and the panel scrolls without closing.
  - Keys at the phone keyboard's sizes and layout: tool row, no number row (digits on the
    top row), ?123 , ☺ space . ⏎, two symbol pages, a number pad, @ and / for email and
    web fields.
  - Emoji with groups, recents, search and remembered skin tones; emoticons.
  - GIFs and stickers drawn on the phone from the buddies, sent into apps that take
    pictures, copied otherwise.
  - A one-hour clipboard in memory, a paste chip for fresh copies, voice typing handed to
    the phone's voice keyboard, and All tools.
  - A control center you can edit: pick, remove and drag tiles, shape, columns, color,
    background, and which sections show.
- **Next, if wanted:**
  - Emoji suggestions in the strip as you type words ("pizza" → 🍕).
  - Your own photos as stickers, cut out on the phone.
  - Control center pages, and a tile for any app or shortcut.

New in 0.13, a keyboard that's big enough, in the right place, and alive:
- **Done:**
  - Bigger rows and letters, fitted to the screen's height; sideways, no full-screen
    takeover and the keys fit the lower part of the screen.
  - The backdrop reaches under the navigation bar so the keys sit flush; a Position
    setting lifts them higher.
  - Six key motions (spring, jelly, pop up, light up, wave, still), one per look and from
    a world's icon motion, calmer when you type fast.
  - Keys rise in on opening, letters flip on case changes, idle keys breathe and shine.
  - A living background that follows your finger and your typing speed.
  - Animated gallery cards; reduced motion respected.
- **Next, if wanted:**
  - A floating keyboard you can drag anywhere, and a split keyboard for tablets.
  - Key motion that follows the beat of the music playing.

New in 0.12, a keyboard that looks the way you want:
- **Done:**
  - 36 designed keyboard looks in six groups, shown as live mini keyboards, plus all 44
    worlds wearable on the keys alone; Shuffle and Match my home screen.
  - Your own key, letter, edge and background colors with swatches, hue and shade, and a
    warning when letters would be hard to read.
  - Aurora, night sky, plain color and your own photo (shaded) behind the keys.
  - A key effect and key sound of the keyboard's own (nine sounds made in code).
  - Seven keyboard sizes from Mini to Giant, four letter sizes, one-handed on either side.
- **Next, if wanted:**
  - Save your own looks by name and share them by code like world looks.
  - A floating keyboard you can drag anywhere, and a split keyboard for tablets.

New in 0.11, Power mode you'd use every day:
- **Done:**
  - Bedtime: every night (or by hand) gray, night light, Do Not Disturb and held pop-ups,
    with exactly what it changed put back in the morning. Ending it early keeps it off for
    the rest of that night. Its own alarm, re-armed after a restart, update or clock change.
  - Control center tiles for night light, grayscale, block ads and bedtime; battery saver
    flips in place with Power mode.
  - Shizuku set up in four ticked steps, a "start it again" card after a restart, and
    wireless debugging switched on from Aether once phone-wide settings are open.
  - Settings a phone hides from apps are read through the shell when Power mode is on.
- **Next, if wanted:**
  - Bedtime on chosen days only (weekdays, weekends), and a gentle wind-down a few
    minutes before it starts.
  - Try every command on real phones from a few makers and note which ones they block.

New in 0.10, Power mode, the whole phone and not just home:
- **Done:**
  - A shell through Shizuku (a user service Aether runs in Shizuku's process) or root,
    plus the one-command ADB unlock for phone-wide settings.
  - One-tap setup of every special access Aether uses, including the accessibility
    service that Android 13+ otherwise blocks for sideloaded apps.
  - Whole-phone Material You colors from the world (six styles, repaints on world change,
    restores the phone's own), status bar icon hiding, animation speed, night light,
    grayscale, invert, always-on, stay awake, pop-ups, Private DNS.
  - Wi-Fi, Bluetooth, mobile data, airplane, location and NFC flipping in place, on the
    page and on the control center tiles.
  - Stop and freeze apps (with a guard for the phone's own parts and current role
    holders), display size, and restart / power off / recovery / bootloader with a question.
- **Next, if wanted:**
  - Try every command on real phones from a few makers and note which ones they block.
  - Per-app battery limits (`cmd appops set ... RUN_ANY_IN_BACKGROUND ignore`) and
    per-app notification blocking.
  - Hiding the navigation bar's pill and gesture tweaks where the phone allows it.

New in 0.9 (shipped inside 0.10), a keyboard you'd actually type on:
- **Done:**
  - Spell check from a 60,000-word list with word frequencies: an underlined word, a
    three-word strip, fixes only for clear typos (scored by where the keys are), undo on
    backspace, learned words, clean suggestions, sentence capitals and two-space periods.
  - Glide typing with the user's own trail drawn over the keys for the whole word.
  - No question to the app per key: Chrome Keys mirrors the text before the cursor.
  - The Chrome Keys page: shape, colors, backdrop, height, font, letter styles, typing,
    glide trail and feel, with a live keyboard and a field to try it in.
  - Letter styles (bold, script, gothic, bubbles and more) as the honest answer to "fonts
    in other apps".
  - Over-app trails drawn as one swipe-like stroke that follows the scroll, in the user's
    trail, with a shadow for white pages and a switch of its own.
- **Next, if wanted:**
  - An emoji panel and a clipboard strip on the keyboard.
  - More languages (each needs its own word list).
  - Next-word suggestions from word pairs.
  - Voice typing through the phone's speech service.

New in 0.8, a world tour that reaches past home:
- **Done:**
  - Twelve new worlds (Snack Bar, Jet Set, Night Drive, Safari, Planetary, Stargazer,
    Pyramids, Explorer, Circuit, Nature, Reef, Dino Valley), each with its own sky and
    ground, overlay, tap effect, trail, page turn, fonts, haptics, card skin and one of
    the ten World Tour buddies.
  - Chrome Keys shows the world behind see-through keys. The buddy hops from key to key,
    chomps deleted letters, spins on Enter and naps on the space bar. Password fields
    stay plain.
  - Your world behind the phone's real lock screen, as the live wallpaper: sky, weather
    and overlays, and a buddy that naps at night, sits by its charger, hops for a new
    notification and cheers when you unlock. The world's colours go to the phone too. No
    pretend lock on top: the lock stays the phone's.
  - Touch effects over other apps through the accessibility service: a see-through layer
    that never takes a touch, reads no text, and stays off the lock screen, password
    fields and the keyboard.
  - Weather is a choice: real, picked by you, or from notifications. Notification drips
    no longer bring rain on their own.
  - Over your own wallpaper you choose the particles, or none. The floating dots have
    their own switch.
  - Control center: screen timeout, battery saver, NFC, hotspot, cast, next alarm, camera
    and free storage tiles; the volume slider switches between media, ring and alarm.
- **Next, if wanted:**
  - Long-press a tile for the phone's full page.
  - A buddy that wanders onto other apps (it would need "display over other apps").
  - The keyboard's buddy reacting to emoji.
  - A wallpaper buddy that greets you by time of day as the lock screen comes on.
  - A "focus" world that dims everything but one app.

0.7.1: Android Lint at 0 errors (API-level guards, window-based sizes), a touch the system
cancels no longer acts on the buddy, and a release check that the APK is signed with the key
the phone already trusts.

New in 0.7, control and calm:
- **Done:**
  - Buddy commands from a ring that fans out when you hold your buddy: sit, dance, a
    trick (six kinds), roll, follow your finger, speak, nap and the house. The Buddy
    House has them too.
  - Four more idle moves: sneeze, shake, twirl, hum.
  - The pull-down opens the themed notification center across the whole width again,
    with home showing through; the control center is one tap or one more pull away, in
    the world's colors (a pull that starts on the cards counts). The 0.6 split is a
    switch. Screen readers read the panel's cards and buttons one by one.
  - Crash fixes for real phones, a crash card with Copy and Share, and soak tests.
- **Next, if wanted:** commands for the whole crew at once, teaching a buddy a trick
  of your own (record a gesture, it repeats it), and a "come here" that takes it to
  any spot you tap.

New in 0.6, Aether OS, seasons and living buddies:
- **Done:**
  - Aether's own status bar on home, a control center with 12 tiles, brightness and
    volume sliders and the song playing, a 3D app switcher, the Aether OS hub (special
    access, features, About), a boot animation, and double-tap to lock with a plain
    explanation before Aether asks for the accessibility service.
  - Eight seasonal worlds (Halloween, Holi, Valentine's, Christmas, Diwali, Hanukkah,
    Kwanzaa, Lunar New Year), with their own skies, grounds, overlays, taps, trails, page
    turns, icon shapes, card skins and buddies.
  - 122 seasonal fonts bundled from the Google Fonts collections; a font library of every
    Google family by season, theme and shape; living variable fonts; Import a font.
  - Buddies pull faces, show signs, fidget, can be petted and poked, watch your finger,
    notice new notifications and wave when you come back.
  - Fixed: gentle rubs on a buddy used to read as a hold and lift it toward its house.
- **Not built, and why:**
  - Replacing the lock screen itself (its clock, PIN pad and notifications), the phone's
    shade outside home, and other apps' status bars: Android keeps those for the system.
    Aether paints behind the lock instead.
  - App previews in the switcher: Android only gives app screenshots to the system.
  - Switching Wi-Fi, Bluetooth, mobile data or airplane mode directly: not allowed for
    apps since Android 10, so the tiles open the phone's panels.
  - Fonts from paid font stores: licensed per buyer, so they can't ship in the app. Import
    a font covers ones you own.

New in 0.5, themed worlds:
- **Done:**
  - Nine worlds (Wizard, Military, Math Lab, Magical Girl, Pink Silk, Edgy, Cartoon,
    Punk, Goth), each with its own sky, overlays, tap effect, finger trail, page turn,
    fonts and a resident buddy. The look guide knows their words.
  - 12 clock fonts and 9 text fonts; the text font now reaches every sheet and menu.
  - A second stacked overlay, and overlays that can draw over everything.
  - Finger-trail ribbons (14 kinds) and 10 page turns; speed lines on a hard flick.
  - Aether's own notification center with 10 card skins: swipe to dismiss, tap to open,
    clear all.
  - Fixed: drags on the empty sky between the clock and the apps now reach the drawer
    and the notification pull-down.
- **Not built:**
  - Notification actions (reply, mark as read) and grouped conversations in the center.
    Cards open the notification or dismiss it; the phone's shade is one tap away.
  - A per-app choice of page turn or trail: they are one setting for the whole home.

New in 0.4, finishing the Blueprint:
- **Done:**
  - All 88 buddies in 12 series and 21 art styles; props follow the style.
  - Buddy life: six needs, 10 personalities, free will over 69 activities, freedom
    levels, a crew of three, growing up through four stages, streaks, adventures with
    souvenirs, rare moments, memory, and the Buddy House with care, closet, fit shop,
    log and cards.
  - Sounds made on the phone, buddy voices, your own tap sound, the Aether chime as a
    notification sound, and quiet hours.
  - Real beat sync with the audio permission (loudness only, in memory).
  - Real weather from Open-Meteo, on the glass and on the buddies.
  - Aether sky live wallpaper; hosting other apps' widgets; buddy and lava lamp widgets.
  - Social without a server: share cards with QR codes, links, scan from a picture,
    take one layer of a look, buddy visits and gift codes.
  - The look guide: plain words and a few commands, with Undo.
- **Not built, and why:**
  - Rive animation: buddies are drawn in code so they can take any art style; a Rive
    file would be one fixed drawing.
  - Live social (friend lists, seeing a friend's buddy in real time): needs a server.
  - A look guide that understands any sentence: needs a language model, on a server or
    a large one on the phone. This one is rules.

From the Blueprint (version 0.3): the icon studio (19 materials, 10 tile shapes, 24
stackable effects, 16 motions, 6 label styles), the mood dial, per-app materials,
use-shine and gravity, 14 click packs, pinch gestures and 18 tap styles, 16
backgrounds, 18 screen overlays, 13 clock styles, 5 dock styles, 5 drawer layouts, 16
presets, phone reactions, VIPs and keyword reactions, vibe from the song, the focus
puddle, Chrome Keys, nightstand mode and share codes.

From idea book 2 and your earlier messages (version 0.2): 10 presets, 13 clock fonts,
11 text fonts, crits and combos, notification weather with drip badges, rich haptics,
layers to the left of home, swipe-to-open, the first-run home-app prompt, cover-flow and
jukebox drawers with the A–Z rail, and living icons.

**Next up:** drag to rearrange icons, then folders; melt-launch; notification actions
(reply, mark as read) in the notification center; a world that changes with the
calendar (Halloween in October, and so on); testing on a real phone.

## 1. Interactions only a liquid-metal launcher can do

| Idea | What happens | Effort |
|---|---|---|
| **Melt-launch** | The icon you tap melts into a chrome pool that floods the screen, then the app opens. When you come back home, the icons drip back up out of the dock. | Medium |
| **Puddle folders** | Drag one icon onto another and they merge into one wobbling blob. Tap it and the blob splits open into the apps. | Medium |
| **Taffy drag** | Icons stretch like taffy while you drag them and snap into the grid with a "clink" haptic. Neighbors lean away to make room. | Medium |
| **Liquid battery dock** | The dock fills with chrome up to your battery level and sloshes when you tilt the phone. It glows while charging. | Easy |
| **Drip badges** *(built: a droplet with the count)* | Next step: about one droplet per message, and they fall and splash when you open the app. | Easy now |
| **Freeze to focus** *(built in 0.3 as the focus puddle)* | Apps you mark as distracting melt into a puddle while focus runs, and opening one takes a long-press. Still to do: start it on its own when Do Not Disturb turns on. | Easy now |
| **Rainbow drawer** | Sort the drawer by icon color. The app already measures every icon's color, and a hue-sorted grid of neon rims makes a striking screenshot. | Easy |
| **Stretchy overscroll** | Pulling past the end of a list stretches the content like liquid metal instead of the stock glow. | Easy |
| **Haptic materials** | Each metal feels different under your finger: gold is a heavy *thud*, holo a crisp *tick*, toxic a squishy double pulse, ice a sharp *click*. Android 11+ supports this. | Easy |
| **Typing in chrome** | Letters in the search bar drop in as metal beads that settle into text. | Easy |

## 2. Drip, round 2 (the buddy is in the build now)

- **Visitors.** When you paste a friend's share code, their buddy visits your dock for a
  day, made of *their* material. It's social without a server, and every share brings a
  guest.
- **Rides the clock.** Drip climbs onto the clock and sits on the digits, then gets
  flicked off when the minute rolls over.
- **Reflects your day.** Drip's chrome mirrors the sky behind it, so it looks warm at
  sunset and blue under the aurora. It also "wears" the weather: a little puddle-umbrella
  when it rains.
- **Petting** *(built in 0.6)*. Rubbing back and forth makes it lean in, tick under your
  finger, then show hearts and purr.
- **Shy mode.** Drip notices when you've been scrolling for a while and curls up quietly
  in the corner. It's the opposite of attention bait, and that is a story worth telling.

## 3. Sharing and growth

- **Setup cards.** One tap turns your look into a trading-card image with the preset
  name, Drip in your material, the share code and a QR code. Post it to TikTok or
  Instagram. Scanning the QR code, or opening a `drip://` link, applies the look.
- **Before and after clip.** A built-in 6-second clip that starts on your stock home
  screen, then melts into the new one. Before-and-after videos are the format that sells
  launchers.
- **Code of the day.** Feature one setup code each day inside the app. It brings people
  back without guilt mechanics.

## 4. Things a launcher needs before people switch

Most people uninstall a launcher because something basic is missing, not because of the
looks. In rough order:

1. Notification badges *(built)*.
2. Home screen widgets (`AppWidgetHost`).
3. Folders.
4. Hidden apps.
5. **Icon pack support** (the Nova/ADW format, which hundreds of packs use), plus
   chrome framing for packs.
6. Import your layout from another launcher.
7. Double-tap to lock *(built in 0.6, with the explanation first)*.
8. Backup and restore of the layout.

## 5. Making the chrome even more real

- **Shader chrome (Android 13+).**
  - Swap the gradient for an AGSL shader that bends a reflection of your wallpaper across
    each glyph, with curvature taken from its edges.
  - It would look like real liquid metal, and the drips could refract what's behind them.
  - Keep today's gradient as the fallback on older phones.
- **Battery reputation.**
  - Drop the animation clock to 30 fps after 10 seconds without touches.
  - Pause it completely after a minute of no input, and resume on the next touch.
  - These two changes would save the most battery.

## 6. If you want the trades angle

Your idea book mentions an electrician edition, and this repository is called
Electrical-Exam, so here are two ideas:

- **Study buddy.** Volt, in a hard hat, asks one exam flashcard per unlock. Correct
  answers power it up (positive streaks only), and wrong ones show the code reference.
- **Job-site mode.** A chrome toolbox page with a flashlight, level, voltage-drop and
  conduit-fill calculators, and a quick photo log. All of it in your material.

## 7. On your §11 decisions (my recommendations)

1. **Name.** Keep "Chrome" out of the name: it's a Google trademark in exactly this space
   (browsers and Android apps). The *Drip* direction works well because the buddy, the
   overlay and the share codes (`DRIP-…`) all reinforce one word. Do a trademark search
   before you commit to it. "Aether" in the code is a placeholder; changing the package
   id is quick to do now and painful after release.
2. **Hero buddy.** Launch with Drip, because it *is* the material. Make Volt the first
   add-on and the face of the trades edition.
3. **Buddy energy.** Cute face, cool material: a streetwear mascot that blinks. The face
   keeps it lovable and the chrome keeps it cool.
4. **Business model.** Start with a one-time Pro purchase. Launcher users dislike
   subscriptions, and you can still sell buddies and fits individually. Add monthly
   drops once there's a community asking for more.
5. **First money.** Lead with the free launcher, because share codes are your growth
   engine and every code needs the app to work. Stickers and Etsy packs make a good side
   income, and they double as ads for it.
