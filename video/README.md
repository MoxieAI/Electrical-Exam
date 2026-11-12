# NEC Mastery Explainer — video pipeline

One command renders **`nec_mastery_explainer.mp4`**: a 90-second, 1920×1080, 24 fps explainer titled
*"The National Electrical Code (NFPA 70): From 1897 to the Modern Grid — Why Knowing the Code Separates Pros from Installers"*.

Everything is generated: the voiceover (Gemini TTS), every frame (procedural 2D canvas, no image assets), a quiet
ambient bed, and the final H.264 + AAC mux (FFmpeg). The look is liquid chrome over a dark cosmic backdrop, with
optical-illusion layers (moiré rings, a time tunnel, warped grids, an op-art vortex).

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
npm run build          # full film with Gemini voiceover -> nec_mastery_explainer.mp4
npm run preview        # same film, silent, timed from the storyboard (no API key needed)
```

Useful flags (`node build.js --help`):

| Flag | Effect |
| --- | --- |
| `--no-tts` | Skip Gemini; use silent tracks sized to the storyboard (15 / 17 / 20 / 20 / 18 s). |
| `--natural` | Keep the narration at its recorded pace even if the film then runs past 90 s. |
| `--force-tts` | Re-request voiceover instead of reusing `build/audio/tts/`. |
| `--no-bed` | Narration only, no ambient bed. |
| `--png-frames` | Write `build/frames/frame_#####.png` first, then stitch (about 7 GB of disk). |
| `--scene N` | Render one scene as a silent clip: `npm run scene -- 3`. |
| `--still T,...` | PNG stills at global seconds or `scene:seconds`: `npm run still -- 12.5,4:17.6`. |
| `--out FILE` | Write the MP4 somewhere else. |

## How timing works

1. Each scene's transcript is sent to `gemini-3.1-flash-tts-preview` inside the Director's Note prompt
   (`buildTtsPrompt` in `src/config.js`) and saved as a WAV. Results are cached by prompt, model and voice, so
   re-renders don't call the API again. The free tier allows about three TTS requests a minute; when the API
   says to wait, the build waits and carries on.
2. Dead air at the head and tail of each clip is trimmed, then `ffprobe` measures it. A scene lasts
   `lead + voiceover + tail`, rounded to whole frames, so the frame count follows the audio, not the storyboard.
3. Animation beats are cued to phrases in the transcript (`cues` in each scene file). The pauses FFmpeg detects
   in the audio are matched to the transcript's punctuation, and phrase positions are interpolated between them,
   so "By 1897…" or "…Table 310.16" lands on its visual without hand-timing. Edit a transcript and the beats
   move with it.
4. The film is fitted to 90 s. Spare time becomes extra hold after each scene. Narration that runs long is
   tightened with a pitch-preserving tempo change of at most ×1.3; past that cap the film is allowed to run long
   and the build says by how much. The script is about 260 words, so expect the narration to be sped up by
   roughly a quarter to make 90 s. `--natural` keeps the recorded pace and gives a film of about 1:53 instead.

## Layout

```
build.js             single entry point: TTS -> ffprobe -> timeline -> render -> FFmpeg
src/config.js        size, fps, palette, fonts, timing rules, TTS prompt
src/easing.js        cubic-bezier solver; easeInOutCubic, easeOutBack, ...
src/chrome.js        liquid-chrome flow field and metal colour ramps
src/gfx.js           chrome text, kinetic type, neon lines, glass panels, marks
src/cosmos.js        nebula backdrop, stars, optical-illusion layers
src/hud.js           bottom timeline (1881 -> 2026+) and active code reference
src/timeline.js      scene lengths, cue times, HUD tracks
src/render.js        frame composer, scene transitions, bloom
src/tts.js           Gemini voiceover
src/audio.js         narration fitting and assembly, ambient bed
src/ffmpeg.js        ffmpeg / ffprobe wrappers
src/scenes/          the five scenes
```

## Code references shown on screen

The worked numbers are real and worth re-checking against the edition you work under:

- Table 310.16: #10 Cu THHN, 90 °C column, 40 A; ×0.80 for 4–6 current-carrying conductors (310.15(C)(1)) = 32 A.
- Table 250.122: 30 A overcurrent device → #10 Cu equipment grounding conductor.
- Chapter 9, Tables 1, 4 and 5: six #10 THHN (0.0211 in² each) = 0.127 in² against 0.213 in² (40 % of ¾" EMT).
- 314.16: 4" square × 1½" box = 21.0 in³; #12 conductors at 2.25 in³ each.
- The opening scene cites Article 90.1 as the Code's purpose, which is where it sat through the 2020 edition.
  Since the 2023 edition the purpose statement is 90.2(A), which is the reference the closing scene uses.
