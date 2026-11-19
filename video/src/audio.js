// Soundtrack assembly: fits the narration to the target length, lays each
// scene's voiceover onto the timeline, and synthesises a quiet cosmic bed.

import fs from 'node:fs/promises';
import path from 'node:path';
import { TIMING } from './config.js';
import { FFMPEG, run, runCapture, probeDuration } from './ffmpeg.js';
import { pcmToWav } from './tts.js';
import { overheadSeconds } from './timeline.js';
import { rng } from './gfx.js';

const RATE = 48000;

// Silent stand-ins sized from the storyboard, for previews without Gemini.
export async function writeSilentNarration(scenes, dir) {
  await fs.mkdir(dir, { recursive: true });
  const paths = [];
  for (const [index, scene] of scenes.entries()) {
    const last = index === scenes.length - 1;
    const seconds = scene.storyboardSeconds - TIMING.lead - TIMING.tail - (last ? TIMING.outro : 0);
    const file = path.join(dir, `${scene.id}.wav`);
    await fs.writeFile(file, pcmToWav(Buffer.alloc(Math.round(seconds * 24000) * 2), 24000, 1));
    paths.push(file);
  }
  return paths;
}

const TRIM = 'silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.03';

// Prepare the narration for the timeline:
//  1. trim the dead air TTS leaves at the head and tail of every clip;
//  2. set the pace with a pitch-preserving tempo change: for a cut with a
//     target length, just enough to fit (capped at cut.maxTempo); otherwise
//     the cut's fixed tempo.
// Returns the processed WAVs with their ffprobe-measured durations.
export async function fitNarration(wavs, dir, { cut, natural = false, trim = true, log = console.log } = {}) {
  await fs.mkdir(dir, { recursive: true });
  const trimmed = [];
  const durations = [];
  for (const wav of wavs) {
    const original = await probeDuration(wav);
    const out = path.join(dir, path.basename(wav).replace(/\.wav$/, '.trim.wav'));
    let kept = 0;
    if (trim) {
      await run(FFMPEG, ['-y', '-v', 'error', '-i', wav, '-af', `${TRIM},areverse,${TRIM},areverse`, '-c:a', 'pcm_s16le', out]);
      kept = await probeDuration(out).catch(() => 0);
    }
    // A clip that trims away to (almost) nothing was silent; leave it whole.
    const usable = kept > original * 0.5;
    trimmed.push(usable ? out : wav);
    durations.push(usable ? kept : original);
  }
  const total = durations.reduce((a, b) => a + b, 0);
  let tempo = 1;
  let budget = null;
  if (cut.targetSeconds) {
    budget = cut.targetSeconds - overheadSeconds(wavs.length);
    // Aim a hair under the budget: the slack is handed back as hold time, so
    // the film lands on the target frame count exactly.
    if (total / budget > 1.004) tempo = Math.min(total / (budget - 0.12), cut.maxTempo);
  } else {
    tempo = cut.tempo || 1;
  }
  if (natural || Math.abs(tempo - 1) < 0.002) return { wavs: trimmed, durations, tempo: 1, total, budget };
  log(
    `  narration is ${total.toFixed(2)}s` +
      (budget ? ` against a ${budget.toFixed(2)}s budget` : '') +
      `: tempo x${tempo.toFixed(3)}`,
  );
  const fitted = [];
  const fittedDurations = [];
  for (const wav of trimmed) {
    const out = path.join(dir, path.basename(wav).replace(/(\.trim)?\.wav$/, '.fit.wav'));
    await run(FFMPEG, ['-y', '-v', 'error', '-i', wav, '-af', `atempo=${tempo.toFixed(5)}`, '-c:a', 'pcm_s16le', out]);
    fitted.push(out);
    fittedDurations.push(await probeDuration(out));
  }
  return { wavs: fitted, durations: fittedDurations, tempo, total, budget };
}

// Pauses inside a narration clip, as [{ start, end }] in seconds. The timeline
// pins transcript punctuation to these so cues land on the spoken phrase.
export async function detectPauses(wav) {
  const report = await runCapture(FFMPEG, ['-hide_banner', '-nostats', '-i', wav, '-af', 'silencedetect=noise=-38dB:d=0.12', '-f', 'null', '-']);
  const pauses = [];
  let open = null;
  for (const line of report.split('\n')) {
    const start = /silence_start: ([\d.]+)/.exec(line);
    const end = /silence_end: ([\d.]+)/.exec(line);
    if (start) open = parseFloat(start[1]);
    if (end && open !== null) {
      pauses.push({ start: open, end: parseFloat(end[1]) });
      open = null;
    }
  }
  return pauses;
}

// Place every scene's voiceover at its lead-in and pad to the scene's exact
// frame-derived length, then join them into one continuous track.
export async function assembleNarration(timeline, wavs, outFile) {
  const args = ['-y', '-v', 'error'];
  const chains = [];
  timeline.scenes.forEach((entry, i) => {
    args.push('-i', wavs[i]);
    const lead = Math.round(TIMING.lead * 1000);
    const dur = entry.dur.toFixed(6);
    chains.push(
      `[${i}:a]aresample=${RATE},aformat=sample_fmts=fltp:channel_layouts=stereo,` +
        `adelay=${lead}:all=1,apad=whole_dur=${dur},atrim=0:${dur},asetpts=N/SR/TB[a${i}]`,
    );
  });
  const joined = timeline.scenes.map((_, i) => `[a${i}]`).join('');
  chains.push(`${joined}concat=n=${timeline.scenes.length}:v=0:a=1[out]`);
  args.push('-filter_complex', chains.join(';'), '-map', '[out]', '-c:a', 'pcm_s16le', '-ar', String(RATE), outFile);
  await run(FFMPEG, args);
}

// Ambient bed: a slow detuned drone, a faint shimmer, and a filtered-noise
// swell under every scene change. Deliberately quiet; it sits under the voice.
export async function synthesizeBed(timeline, outFile) {
  const total = Math.ceil(timeline.duration * RATE);
  const left = new Float32Array(total);
  const right = new Float32Array(total);
  const TAU = Math.PI * 2;

  const drone = [
    [55.0, 0.05], [82.41, 0.035], [110.0, 0.03], [164.81, 0.018], [220.0, 0.01],
  ];
  const shimmer = [[659.25, 0.0035], [987.77, 0.0028], [1318.5, 0.002]];
  for (let n = 0; n < total; n++) {
    const t = n / RATE;
    let l = 0;
    let r = 0;
    for (const [f, a] of drone) {
      const swell = 0.7 + 0.3 * Math.sin(TAU * 0.07 * t + f);
      l += Math.sin(TAU * (f - 0.18) * t) * a * swell;
      r += Math.sin(TAU * (f + 0.18) * t + 0.6) * a * swell;
    }
    for (const [f, a] of shimmer) {
      const trem = 0.5 + 0.5 * Math.sin(TAU * 0.11 * t + f * 0.01);
      l += Math.sin(TAU * f * t) * a * trem;
      r += Math.sin(TAU * f * 1.003 * t) * a * (1 - trem * 0.6);
    }
    left[n] = l;
    right[n] = r;
  }

  // Whoosh centred on each cut, plus one into the closing line.
  const rand = rng(70);
  const hits = timeline.scenes.slice(1).map((e) => e.start);
  for (const at of hits) {
    const span = 1.5;
    const begin = Math.max(0, Math.floor((at - span * 0.55) * RATE));
    const count = Math.floor(span * RATE);
    let lp = 0;
    let lp2 = 0;
    for (let k = 0; k < count && begin + k < total; k++) {
      const u = k / count;
      const env = Math.sin(Math.PI * u) ** 2.2;
      const cutoff = 0.015 + 0.2 * Math.sin(Math.PI * u) ** 2; // filter opens, then closes
      lp += cutoff * (rand() * 2 - 1 - lp);
      lp2 += cutoff * (lp - lp2);
      const pan = u;
      left[begin + k] += lp2 * env * 0.55 * (1 - pan * 0.6);
      right[begin + k] += lp2 * env * 0.55 * (0.4 + pan * 0.6);
    }
  }

  const pcm = Buffer.alloc(total * 4);
  const fadeIn = 1.2 * RATE;
  const fadeOut = 1.6 * RATE;
  for (let n = 0; n < total; n++) {
    const fade = Math.min(1, n / fadeIn, (total - n) / fadeOut);
    const shaped = fade * fade * (3 - 2 * fade);
    pcm.writeInt16LE(Math.round(Math.max(-1, Math.min(1, left[n] * shaped)) * 32767), n * 4);
    pcm.writeInt16LE(Math.round(Math.max(-1, Math.min(1, right[n] * shaped)) * 32767), n * 4 + 2);
  }
  await fs.writeFile(outFile, pcmToWav(pcm, RATE, 2));
}
