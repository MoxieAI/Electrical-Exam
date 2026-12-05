# Brainstorm, round 2

These ideas build on your *Chrome Launcher* idea book; I left out what it already covers.
Each one is rated by how hard it is to build on top of this code.

## Status: what's built (version 0.2)

From idea book 2 and your requests:
- **Done:**
  - All 10 presets.
  - 13 clock fonts (4 living) and 11 text fonts.
  - Five clock styles.
  - Crits and combos.
  - Notification weather with drip badges.
  - New tap styles and screen overlays.
  - Rich haptics.
  - Drip cheering on charge.
  - Version 2 share codes.
- **Done, from your messages:**
  - Layers to the left of home, three by default and up to five.
  - Swipe left to open an app of your choice.
  - A first-run prompt to become the home app.
  - Cover-flow and jukebox-wheel drawers with an A–Z rail.
  - Living icons that animate what each app does.
- **Next up:**
  - Drag to rearrange icons, then folders and widgets.
  - Melt-launch.
  - Visitors and petting for Drip.
  - Setup cards with QR codes.

## 1. Interactions only a liquid-metal launcher can do

| Idea | What happens | Effort |
|---|---|---|
| **Melt-launch** | The icon you tap melts into a chrome pool that floods the screen, then the app opens. When you come back home, the icons drip back up out of the dock. | Medium |
| **Puddle folders** | Drag one icon onto another and they merge into one wobbling blob. Tap it and the blob splits open into the apps. | Medium |
| **Taffy drag** | Icons stretch like taffy while you drag them and snap into the grid with a "clink" haptic. Neighbors lean away to make room. | Medium |
| **Liquid battery dock** | The dock fills with chrome up to your battery level and sloshes when you tilt the phone. It glows while charging. | Easy |
| **Drip badges** *(built: a droplet with the count)* | Next step: about one droplet per message, and they fall and splash when you open the app. | Easy now |
| **Freeze to focus** | Turning on Focus or Do Not Disturb freezes the screen into Ice. Apps you mark as distracting freeze solid, and opening one takes a long-press to crack the ice. Unfreezing melts the screen back to your material. | Medium |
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
- **Petting.** Rubbing back and forth on Drip makes it purr: a soft haptic buzz and
  hearts made of droplets.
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
7. Double-tap to lock (needs an accessibility service; explain why when you ask for it).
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
