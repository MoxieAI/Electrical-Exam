// Turns measured voiceover durations into a frame-accurate timeline: scene
// lengths, cue times inside each scene, and the HUD's year / code-ref tracks.

import { FPS, TIMING } from './config.js';
import { easeInOutCubic, prog, lerp } from './easing.js';

// Rough spoken length of each character, so a phrase's position in the
// transcript maps to a time in the audio. Digits and initialisms are spoken
// long ("1897" -> "eighteen ninety-seven"); punctuation is a breath.
function speechWeights(text) {
  const weights = new Float64Array(text.length);
  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    let w = 1;
    if (/[0-9]/.test(ch)) w = 4;
    else if (/[A-Z]/.test(ch) && (/[A-Z]/.test(text[i + 1] || '') || /[A-Z]/.test(text[i - 1] || ''))) w = 2.6;
    else if (ch === ',' || ch === ';') w = 5;
    else if ('.:!?—'.includes(ch)) w = 9;
    weights[i] = w;
  }
  return weights;
}

// Resolve { name: 'phrase' | ['phrase', offsetSeconds] } to scene-local seconds.
function resolveCues(scene, voiceStart, voiceDur) {
  const text = scene.transcript;
  const weights = speechWeights(text);
  const total = weights.reduce((a, b) => a + b, 0);
  const out = {};
  for (const [name, spec] of Object.entries(scene.cues || {})) {
    const [phrase, offset] = Array.isArray(spec) ? spec : [spec, 0];
    const at = text.indexOf(phrase);
    if (at < 0) throw new Error(`Scene "${scene.id}": cue "${name}" phrase not in transcript: "${phrase}"`);
    let before = 0;
    for (let i = 0; i < at; i++) before += weights[i];
    out[name] = voiceStart + voiceDur * (before / total) + offset;
  }
  out.voiceStart = voiceStart;
  out.voiceEnd = voiceStart + voiceDur;
  return out;
}

// Seconds of the running time that are not narration (leads, tails, outro).
export const overheadSeconds = (sceneCount) => sceneCount * (TIMING.lead + TIMING.tail) + TIMING.outro;

// `voiceDurations[i]` is the measured length of scene i's narration (seconds).
export function buildTimeline(scenes, voiceDurations) {
  const natural = voiceDurations.map(
    (d, i) => TIMING.lead + d + TIMING.tail + (i === voiceDurations.length - 1 ? TIMING.outro : 0),
  );
  const naturalTotal = natural.reduce((a, b) => a + b, 0);
  // Short of the target? Share the spare time out as extra hold after each
  // voiceover, so the film still lands exactly on the target length.
  const spare = Math.max(0, TIMING.targetSeconds - naturalTotal);
  const voiceTotal = voiceDurations.reduce((a, b) => a + b, 0);

  const entries = [];
  let clock = 0;
  let frameCursor = 0;
  scenes.forEach((scene, index) => {
    const voiceDur = voiceDurations[index];
    const ideal = natural[index] + spare * (voiceDur / voiceTotal);
    clock += ideal;
    const endFrame = Math.round(clock * FPS);
    const frames = endFrame - frameCursor;
    const dur = frames / FPS;
    const cue = resolveCues(scene, TIMING.lead, voiceDur);
    entries.push({
      scene,
      index,
      startFrame: frameCursor,
      frames,
      start: frameCursor / FPS,
      dur,
      voiceDur,
      cue,
      hud: scene.hud(cue, dur),
    });
    frameCursor = endFrame;
  });

  // Flatten the HUD tracks onto the global clock.
  const years = [];
  const codes = [];
  for (const e of entries) {
    for (const [t, year, travel = 0.9] of e.hud.years) years.push({ t: e.start + t, year, travel });
    for (const [t, code, sub = ''] of e.hud.codes) codes.push({ t: e.start + t, code, sub });
  }
  years.sort((a, b) => a.t - b.t);
  codes.sort((a, b) => a.t - b.t);

  return {
    scenes: entries,
    totalFrames: frameCursor,
    duration: frameCursor / FPS,
    naturalTotal,
    years,
    codes,
  };
}

export function sceneAtFrame(timeline, frame) {
  for (const e of timeline.scenes) {
    if (frame < e.startFrame + e.frames) return e;
  }
  return timeline.scenes[timeline.scenes.length - 1];
}

// HUD state at global time T: the playhead eases from each year to the next.
export function hudAt(timeline, T) {
  let year = timeline.years[0].year;
  for (const k of timeline.years) {
    if (T < k.t) break;
    year = lerp(year, k.year, easeInOutCubic(prog(T, k.t, k.travel)));
  }
  let active = timeline.codes[0];
  for (const k of timeline.codes) {
    if (T >= k.t) active = k;
  }
  return { year, code: active.code, sub: active.sub, codeAge: T - active.t };
}
