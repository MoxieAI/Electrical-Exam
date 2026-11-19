# NEC Mastery Explainer — video pipeline

One command renders the explainer *"The National Electrical Code (NFPA 70): From 1897 to the Modern Grid — Why
Knowing the Code Separates Pros from Installers"* at 1920×1080, 24 fps, in two cuts:

| Cut | Output | What it is |
| --- | --- | --- |
| `full` (default) | `nec_mastery_explainer.mp4` | About 6½ minutes. The history and the pitch, then a walk through one house, from the utility pole to the last receptacle, showing where each article applies and how they hand off to each other. |
| `short` | `nec_mastery_explainer_90s.mp4` | The original 90-second film. |

Everything is generated: the voiceover (Gemini TTS), every frame (procedural 2D canvas, no image assets), a quiet
ambient bed, and the final H.264 + AAC mux (FFmpeg). The look is liquid chrome over a dark cosmic backdrop, with
optical-illusion layers (moiré rings, a time tunnel, warped grids, an op-art vortex).

## What the full cut covers

After the four opening scenes (history, the living code, the installer trap, the code as a superpower), nine
chapters fly a camera around one cross-section of a house. Each lights up the equipment it talks about, stacks
the code references on the right and works the numbers on screen.

| # | Chapter | Articles | On screen |
| --- | --- | --- | --- |
| 1 | The ground rules | 100, 110, 200 | Continuous load (3 h → 125%), listing, terminal temperatures, the 30 in × 36 in × 6½ ft working space, the white/gray neutral |
| 2 | Sizing the service | 220, 230, 338 (310.12) | Optional-method load calc for 2,400 ft² → 103 A, the 100 A minimum, 200 A at 83% → 2/0 Cu or 4/0 Al, SE cable, the outdoor emergency disconnect |
| 3 | Grounding & bonding | 250, 200 | Two 8 ft rods 6 ft apart, Table 250.66, the water-pipe bond, the main bonding jumper, isolated neutrals downstream, a fault traced back to the transformer |
| 4 | Branch circuits | 240, 210 | 240.4(D) wire-to-breaker sizes, no breakers in bathrooms or clothes closets, the required 20 A circuits, 6 ft and 24 in receptacle spacing, GFCI and AFCI areas |
| 5 | Wiring methods | 300, 334, 320, 330, 338, 340, 518 | All conductors together, 1¼ in holes or a nail plate, Table 300.5 cover, the five cable types in cross-section, assembly occupancies as the line where dwelling practice stops |
| 6 | Boxes & devices | 314, 404, 406, 410 | A box-fill count, fan-rated boxes, the switch-box neutral, TR and WR receptacles, the bathtub zone, recessed-can insulation clearance |
| 7 | The loads | 422, 424, 430 (240.4(G)) | Water heater at 125% → 30 A on #10, baseboard heat at 3,840 W max on 20 A, a 1 HP well pump on #14 with a 20 A breaker |
| 8 | Beyond the walls | 225 (250.32), Ch. 9 Table 8, 680, 725 | A 4-wire feeder to a detached garage, voltage drop from Table 8, the pool's bonding grid and pump GFCI, Class 2 thermostat and doorbell wiring |
| 9 | How it intertwines | All of them | One water-heater circuit traced through seven articles, then every article as a connected map |

Articles 100 and 110 sit at the centre of the closing map because they apply to everything else.

## Setup

Needs Node.js 20.12+ and FFmpeg 4.4+ (`ffmpeg` and `ffprobe` on `PATH`).

```bash
# FFmpeg, if you don't have it
brew install ffmpeg            # macOS
sudo apt-get install -y ffmpeg # Debian / Ubuntu
winget install Gyan.FFmpeg     # Windows

cd video
npm install
cp .env.example .env           # then put your key in GEMINI_API_KEY
```

Fonts (Unbounded, Space Grotesk, JetBrains Mono) arrive as TTFs through `npm install`; nothing else to download.

## Build

```bash
npm run build           # full cut with Gemini voiceover -> nec_mastery_explainer.mp4
npm run build:short     # the 90-second cut                -> nec_mastery_explainer_90s.mp4
npm run preview         # full cut, silent, timed from the storyboard (no API key needed)
npm run preview:short   # 90-second cut, silent
```

Useful flags (`node build.js --help`):

| Flag | Effect |
| --- | --- |
| `--cut full\|short` | Which cut to build (default `full`). |
| `--no-tts` | Skip Gemini; use silent tracks sized from the storyboard. |
| `--natural` | Keep the narration at its recorded pace (no tempo change, no fitting to 90 s). |
| `--force-tts` | Re-request voiceover instead of reusing `build/audio/tts/`. |
| `--no-bed` | Narration only, no ambient bed. |
| `--png-frames` | Write `build/frames/frame_#####.png` first, then stitch (about 7 GB per 90 s). |
| `--scene N` | Render one scene of the cut as a silent clip: `npm run scene -- 7`. |
| `--still T,...` | PNG stills at film seconds, `scene:seconds` or `scene:cue±offset`: `npm run still -- 12.5,7:fault+0.8`. |
| `--out FILE` | Write the MP4 somewhere else. |

## How timing works

1. Each scene's transcript is sent to `gemini-3.1-flash-tts-preview` inside the Director's Note prompt
   (`buildTtsPrompt` in `src/config.js`) and saved as `build/audio/tts/<scene-id>.wav`. Results are cached by
   prompt, model and voice, so the two cuts share narration and re-renders don't call the API again. The free tier
   allows about three TTS requests a minute; when the API says to wait, the build waits and carries on.
2. Dead air at the head and tail of each clip is trimmed, then `ffprobe` measures it. A scene lasts
   `lead + voiceover + tail`, rounded to whole frames, so the frame count follows the audio, not the storyboard.
3. Animation beats are cued to phrases in the transcript (`cues` in each scene file). The pauses FFmpeg detects
   in the audio are matched to the transcript's punctuation, and phrase positions are interpolated between them,
   so "By 1897…" or "…Table 310.16" lands on its visual without hand-timing. Edit a transcript and the beats
   move with it.
4. Pace: the full cut plays the narration at a fixed ×1.15 (pitch preserved). The short cut is fitted to 90 s:
   spare time becomes extra hold after each scene, and narration that runs long is tightened by at most ×1.3.
   Its script is about 260 words, so expect roughly ×1.27. `--natural` skips both.

## Layout

```
build.js                 single entry point: TTS -> ffprobe -> timeline -> render -> FFmpeg
src/config.js            size, fps, palette, fonts, the two cuts, timing rules, TTS prompt
src/easing.js            cubic-bezier solver; easeInOutCubic, easeOutBack, ...
src/chrome.js            liquid-chrome flow field and metal colour ramps
src/gfx.js               chrome text, kinetic type, neon lines, glass panels, marks
src/cosmos.js            nebula backdrop, stars, optical-illusion layers
src/hud.js               bottom timeline (1881 -> 2026+) and active code reference
src/timeline.js          scene lengths, cue times, HUD tracks
src/render.js            frame composer, iris and sweep transitions, bloom
src/tts.js               Gemini voiceover
src/audio.js             narration fitting and assembly, ambient bed
src/ffmpeg.js            ffmpeg / ffprobe wrappers
src/house/world.js       the house: one cross-section of the dwelling and its site, every circuit and device
src/house/chapter.js     chapter framework: camera, code cards, worksheets, title, annotation tools
src/scenes/scene1-5.js   the original five scenes
src/scenes/house/        the nine residential chapters
src/scenes/index.js      which scenes each cut uses, in order
```

## Code references shown on screen

The worked numbers are real; re-check them against the edition your jurisdiction enforces.

- Table 310.16: #10 Cu THHN, 90 °C column, 40 A; ×0.80 for 4–6 current-carrying conductors (310.15(C)(1)) = 32 A.
- Table 250.122: 30 A overcurrent device → #10 Cu equipment grounding conductor.
- Chapter 9, Tables 1, 4 and 5: six #10 THHN (0.0211 in² each) = 0.127 in² against 0.213 in² (40 % of ¾" EMT).
- Chapter 9, Table 8: #6 Cu stranded, 26,240 cmil, 0.491 Ω per 1,000 ft. 150 ft at 40 A: 2 × 150 × 0.491 × 40 ÷ 1,000
  = 5.9 V, 2.5 % of 240 V (the 215.2 informational note suggests 3 % on a feeder, 5 % overall).
- 314.16: 4" square × 1½" box = 21.0 in³; Table 314.16(B) #14 = 2.0, #12 = 2.25, #10 = 2.5 in³ per conductor.
- 220.82 optional method, 2,400 ft² house: 34,400 VA general load → 10,000 + 40 % × 24,400 = 19,760 VA, plus 5,000 VA
  of A/C = 24,760 VA ÷ 240 V = 103 A.
- 310.12: a 200 A dwelling service needs conductors rated 83 % of 200 A = 166 A → 2/0 Cu or 4/0 Al.
- 422.13 / 424.3(B): a 4,500 W water heater is 18.75 A × 125 % = 23.4 A → 30 A on #10 Cu; a 20 A, 240 V baseboard
  circuit carries 16 A × 240 V = 3,840 W at most.
- Table 430.248: 1 HP at 230 V = 8.0 A full-load current; 430.22 conductors at 125 % = 10 A (#14 Cu); Table 430.52
  inverse-time breaker up to 250 % = 20 A. 240.4(G) is what sends motor circuits to Article 430.
- 680.26 bonding is #8 solid copper; 680.22 keeps receptacles at least 6 ft from the pool's inside wall.
- Article 725 is Class 2 and Class 3 power-limited circuits as reorganised in the 2023 edition (Class 1 moved to 724).
- The opening scene cites Article 90.1 as the Code's purpose, which is where it sat through the 2020 edition.
  Since the 2023 edition the purpose statement is 90.2(A), which is the reference the closing scene uses.
