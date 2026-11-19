#!/usr/bin/env node
// NEC explainer — single build script.
//
//   voiceover (Gemini TTS)  ->  ffprobe durations  ->  frame-locked timeline
//   ->  procedural canvas render  ->  FFmpeg (H.264 + AAC)  ->  MP4
//
// Usage: node build.js [--cut full|short] [--no-tts] [--natural] [--force-tts]
//                      [--no-bed] [--png-frames] [--scene N] [--still T[,T...]]
//                      [--out FILE]

import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { parseArgs } from 'node:util';
import { W, H, FPS, CUTS, TTS } from './src/config.js';
import { registerFonts } from './src/fonts.js';
import { CUT_SCENES } from './src/scenes/index.js';
import { buildTimeline } from './src/timeline.js';
import { Renderer } from './src/render.js';
import { synthesizeNarration } from './src/tts.js';
import { writeSilentNarration, fitNarration, detectPauses, assembleNarration, synthesizeBed } from './src/audio.js';
import { FFMPEG, run, assertTools, probeStreams, openEncoder } from './src/ffmpeg.js';

const ROOT = path.dirname(fileURLToPath(import.meta.url));
const BUILD = path.join(ROOT, 'build');

const { values: opt } = parseArgs({
  options: {
    cut: { type: 'string', default: 'full' }, // full (residential walk-through) or short (90 s)
    'no-tts': { type: 'boolean', default: false }, // silent preview timed from the storyboard
    natural: { type: 'boolean', default: false }, // never tempo-fit the narration to 90s
    'force-tts': { type: 'boolean', default: false }, // ignore cached voiceover
    'no-bed': { type: 'boolean', default: false }, // narration only, no ambient bed
    'png-frames': { type: 'boolean', default: false }, // write a PNG sequence, then stitch it
    scene: { type: 'string' }, // render one scene (1-5) as a silent preview clip
    still: { type: 'string' }, // PNG stills at these times: seconds, or scene:seconds
    out: { type: 'string' },
    help: { type: 'boolean', short: 'h', default: false },
  },
});

const log = (msg = '') => process.stdout.write(`${msg}\n`);
const step = (n, msg) => log(`\n[${n}/5] ${msg}`);
const clock = (s) => `${Math.floor(s / 60)}:${(s % 60).toFixed(2).padStart(5, '0')}`;

function loadEnv() {
  for (const file of [path.join(ROOT, '.env'), path.join(ROOT, '.env.local')]) {
    try {
      process.loadEnvFile(file);
    } catch (err) {
      if (err.code !== 'ENOENT') throw err;
    }
  }
}

const videoArgs = (crf = '18') => [
  '-c:v', 'libx264', '-preset', 'medium', '-crf', crf, '-profile:v', 'high', '-level', '4.2',
  '-g', String(FPS * 2), '-bf', '2', '-r', String(FPS),
  '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-color_range', 'tv',
  '-movflags', '+faststart',
];
const TO_YUV = 'scale=out_color_matrix=bt709:out_range=tv,format=yuv420p';

async function renderStills(timeline, renderer, specs) {
  const dir = path.join(BUILD, 'stills');
  await fs.mkdir(dir, { recursive: true });
  for (const spec of specs.split(',')) {
    // "12.5" (film seconds), "7:3.2" (seconds into scene 7) or "7:fault+0.4"
    // (a cue in scene 7, plus an offset).
    let seconds;
    let name;
    if (spec.includes(':')) {
      const [sceneNo, where] = spec.split(':');
      const entry = timeline.scenes[Number(sceneNo) - 1];
      if (!entry) throw new Error(`--still: there is no scene ${sceneNo}`);
      const m = /^([A-Za-z]\w*)([+-][\d.]+)?$/.exec(where);
      if (m) {
        if (!(m[1] in entry.cue)) throw new Error(`--still: scene ${sceneNo} has no cue "${m[1]}"`);
        seconds = entry.start + entry.cue[m[1]] + Number(m[2] || 0);
      } else {
        seconds = entry.start + Number(where);
      }
      name = `s${String(sceneNo).padStart(2, '0')}_${where.replace(/[^\w.+-]/g, '')}`;
    } else {
      seconds = Number(spec);
    }
    const frame = Math.min(timeline.totalFrames - 1, Math.max(0, Math.round(seconds * FPS)));
    const file = path.join(dir, `${name || 'still'}_${(frame / FPS).toFixed(2).padStart(6, '0')}s.png`);
    await fs.writeFile(file, renderer.render(frame).encodeSync('png'));
    log(`  ${path.relative(ROOT, file)}`);
  }
}

// Render frames [from, to) and hand each to `sink`.
async function renderFrames(renderer, from, to, sink) {
  const started = performance.now();
  for (let frame = from; frame < to; frame++) {
    await sink(renderer.render(frame), frame);
    const done = frame - from + 1;
    if (done % FPS === 0 || frame === to - 1) {
      const elapsed = (performance.now() - started) / 1000;
      const rate = done / elapsed;
      const eta = (to - from - done) / rate;
      process.stdout.write(
        `\r  frame ${String(done).padStart(4)}/${to - from}  ${clock(frame / FPS)}  ` +
          `${rate.toFixed(1)} fps  eta ${Math.ceil(eta)}s   `,
      );
    }
  }
  process.stdout.write('\n');
}

async function main() {
  if (opt.help) {
    log((await fs.readFile(fileURLToPath(import.meta.url), 'utf8')).split('\n').slice(1, 10).map((l) => l.replace(/^\/\/ ?/, '')).join('\n'));
    return;
  }
  loadEnv();
  const cut = CUTS[opt.cut];
  const SCENES = CUT_SCENES[opt.cut];
  if (!cut || !SCENES) throw new Error(`--cut must be one of: ${Object.keys(CUTS).join(', ')}`);
  log(cut.title);
  log(
    `${opt.cut} cut · ${SCENES.length} scenes · ${W}x${H} @ ${FPS}fps · ` +
      (cut.targetSeconds ? `target ${cut.targetSeconds}s` : `narration tempo x${cut.tempo}`),
  );
  await assertTools();
  registerFonts();
  await fs.mkdir(BUILD, { recursive: true });

  // 1 ── voiceover
  step(1, opt['no-tts'] ? 'Voiceover: skipped (--no-tts), using silent storyboard timing' : `Voiceover: Gemini TTS (${TTS.model})`);
  const rawWavs = opt['no-tts']
    ? await writeSilentNarration(SCENES, path.join(BUILD, 'audio', 'silent'))
    : await synthesizeNarration(SCENES, { dir: path.join(BUILD, 'audio', 'tts'), force: opt['force-tts'], log });

  // 2 ── measure and lock the timeline to it
  step(2, 'Measuring narration with ffprobe and locking scene lengths');
  const fit = await fitNarration(rawWavs, path.join(BUILD, 'audio', 'fitted'), {
    cut,
    natural: opt.natural || opt['no-tts'],
    trim: !opt['no-tts'],
    log,
  });
  // Pauses in the real audio pin each cue to the phrase it belongs to.
  const pauses = opt['no-tts'] ? [] : await Promise.all(fit.wavs.map(detectPauses));
  const timeline = buildTimeline(SCENES, fit.durations, pauses, { targetSeconds: opt.natural ? null : cut.targetSeconds });
  for (const e of timeline.scenes) {
    log(
      `  scene ${e.index + 1}  ${clock(e.start)} → ${clock(e.start + e.dur)}  ` +
        `voice ${e.voiceDur.toFixed(2)}s  ${String(e.frames).padStart(4)} frames  ` +
        `${opt['no-tts'] ? '' : `${e.pinned} pauses pinned  `}${e.scene.name}`,
    );
  }
  log(`  total ${clock(timeline.duration)} (${timeline.duration.toFixed(3)}s) = ${timeline.totalFrames} frames`);
  if (cut.targetSeconds && Math.abs(timeline.duration - cut.targetSeconds) > 0.05) {
    log(
      `  note: running ${(timeline.duration - cut.targetSeconds).toFixed(2)}s over the ${cut.targetSeconds}s target ` +
        (opt.natural ? '(--natural keeps the narration at its recorded pace)' : `(narration is already at the x${cut.maxTempo} tempo cap)`),
    );
  }

  const renderer = new Renderer(timeline);

  if (opt.still) {
    step(3, 'Rendering stills');
    await renderStills(timeline, renderer, opt.still);
    return;
  }

  if (opt.scene) {
    const entry = timeline.scenes[Number(opt.scene) - 1];
    if (!entry) throw new Error(`--scene must be 1-${timeline.scenes.length}`);
    const out = path.join(BUILD, `preview-${opt.cut}-${String(entry.index + 1).padStart(2, '0')}-${entry.scene.id}.mp4`);
    step(3, `Rendering scene ${entry.index + 1} preview (silent)`);
    const enc = openEncoder([
      '-y', '-v', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgba', '-s', `${W}x${H}`, '-r', String(FPS), '-i', 'pipe:0',
      '-vf', TO_YUV, ...videoArgs('20'), out,
    ]);
    await renderFrames(renderer, entry.startFrame, entry.startFrame + entry.frames, (canvas) => enc.write(canvas.data()));
    await enc.finish();
    log(`  ${path.relative(ROOT, out)}`);
    return;
  }

  // 3 ── soundtrack
  step(3, 'Assembling soundtrack');
  const narration = path.join(BUILD, 'audio', 'narration.wav');
  await assembleNarration(timeline, fit.wavs, narration);
  const bed = path.join(BUILD, 'audio', 'bed.wav');
  if (!opt['no-bed']) await synthesizeBed(timeline, bed);
  log(`  narration.wav${opt['no-bed'] ? '' : ' + bed.wav'}`);

  const audioInputs = ['-i', narration, ...(opt['no-bed'] ? [] : ['-i', bed])];
  const audioGraph = opt['no-bed']
    ? '[1:a]alimiter=limit=0.95[a]'
    : '[1:a]volume=1.0[n];[2:a]volume=0.55[b];[n][b]amix=inputs=2:duration=first:dropout_transition=0:normalize=0,alimiter=limit=0.95[a]';
  const output = path.resolve(opt.out || path.join(ROOT, cut.output));
  const muxArgs = [
    '-filter_complex', `[0:v]${TO_YUV}[v];${audioGraph}`,
    '-map', '[v]', '-map', '[a]', ...videoArgs(),
    '-c:a', 'aac', '-b:a', '192k', '-ar', '48000',
    '-t', timeline.duration.toFixed(6),
    '-metadata', `title=${cut.title}`,
    output,
  ];

  // 4 ── frames
  if (opt['png-frames']) {
    const frames = path.join(BUILD, 'frames');
    await fs.rm(frames, { recursive: true, force: true });
    await fs.mkdir(frames, { recursive: true });
    step(4, `Rendering ${timeline.totalFrames} PNG frames to build/frames/`);
    // FFmpeg writes the PNGs (its encoder is threaded; canvas PNG encoding
    // would hold up the render loop for most of a second per frame).
    const writer = openEncoder([
      '-y', '-v', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgba', '-s', `${W}x${H}`, '-r', String(FPS), '-i', 'pipe:0',
      '-pix_fmt', 'rgb24', '-compression_level', '2', '-start_number', '0', path.join(frames, 'frame_%05d.png'),
    ]);
    await renderFrames(renderer, 0, timeline.totalFrames, (canvas) => writer.write(canvas.data()));
    await writer.finish();
    step(5, 'Stitching PNG frames and audio with FFmpeg');
    await run(FFMPEG, [
      '-y', '-v', 'error', '-framerate', String(FPS), '-i', path.join(frames, 'frame_%05d.png'), ...audioInputs, ...muxArgs,
    ]);
  } else {
    step(4, `Rendering ${timeline.totalFrames} frames straight into FFmpeg`);
    const enc = openEncoder([
      '-y', '-v', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgba', '-s', `${W}x${H}`, '-r', String(FPS), '-i', 'pipe:0',
      ...audioInputs, ...muxArgs,
    ]);
    await renderFrames(renderer, 0, timeline.totalFrames, (canvas) => enc.write(canvas.data()));
    step(5, 'Finalising H.264 + AAC MP4');
    await enc.finish();
  }

  const info = await probeStreams(output);
  const v = info.streams.find((s) => s.codec_type === 'video');
  const a = info.streams.find((s) => s.codec_type === 'audio');
  log(`\nDone: ${output}`);
  log(
    `  ${v.codec_name} ${v.width}x${v.height} ${v.r_frame_rate} fps ${v.pix_fmt}, ${v.nb_frames} frames · ` +
      `${a.codec_name} ${a.sample_rate} Hz ${a.channels}ch · ${Number(info.format.duration).toFixed(2)}s · ` +
      `${(Number(info.format.size) / 1048576).toFixed(1)} MB`,
  );
}

main().catch((err) => {
  process.stderr.write(`\nBuild failed: ${err.message}\n`);
  process.exit(1);
});
