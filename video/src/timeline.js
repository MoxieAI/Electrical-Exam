// Turns measured voiceover into a frame-accurate timeline: scene lengths, cue
// times inside each scene, and the HUD's year / code-reference tracks.

import { FPS, TIMING } from './config.js';
import { easeInOutCubic, prog, lerp } from './easing.js';

// Rough spoken length of each character. Digits and initialisms are spoken
// long ("1897" -> "eighteen ninety-seven"); punctuation is a breath.
function speechWeights(text) {
  const weights = new Float64Array(text.length);
  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    let w = 1;
    if (/[0-9]/.test(ch)) w = 4;
    else if (/[A-Z]/.test(ch) && (/[A-Z]/.test(text[i + 1] || '') || /[A-Z]/.test(text[i - 1] || ''))) w = 2.6;
    else if (ch === ',' || ch === ';') w = 2.5;
    else if ('.:!?—'.includes(ch)) w = 5;
    weights[i] = w;
  }
  return weights;
}

// Punctuation that a narrator is likely to pause on, with how strongly.
function pauseMarks(text) {
  const marks = [];
  for (let i = 0; i < text.length - 1; i++) {
    const ch = text[i];
    const spaced = text[i + 1] === ' ';
    if (ch === '—') marks.push({ index: i, strength: 0.85 });
    else if ('.!?'.includes(ch) && spaced) marks.push({ index: i, strength: 1 });
    else if (ch === ':' && spaced) marks.push({ index: i, strength: 0.85 });
    else if ((ch === ',' || ch === ';') && spaced) marks.push({ index: i, strength: 0.5 });
  }
  return marks;
}

// Best order-preserving pairing of punctuation marks with detected pauses.
// `estimate[i]` is where mark i's pause is currently expected, in seconds.
function matchPauses(marks, estimate, pauses, tolerance) {
  const n = marks.length;
  const m = pauses.length;
  const score = (i, j) => {
    const gap = Math.abs(estimate[i] - (pauses[j].start + pauses[j].end) / 2);
    if (gap > tolerance) return -Infinity;
    const length = Math.min(pauses[j].end - pauses[j].start, 0.6);
    return 1 + marks[i].strength * length * 3 - (gap / tolerance) ** 2;
  };
  const best = Array.from({ length: n + 1 }, () => new Float64Array(m + 1));
  for (let i = 1; i <= n; i++) {
    for (let j = 1; j <= m; j++) {
      best[i][j] = Math.max(best[i - 1][j], best[i][j - 1], best[i - 1][j - 1] + score(i - 1, j - 1));
    }
  }
  const pairs = [];
  let i = n;
  let j = m;
  while (i > 0 && j > 0) {
    if (best[i][j] === best[i - 1][j]) i--;
    else if (best[i][j] === best[i][j - 1]) j--;
    else {
      pairs.push([marks[i - 1], pauses[j - 1]]);
      i--;
      j--;
    }
  }
  return pairs.reverse();
}

// Map a character position in the transcript to seconds into its audio clip.
//
// The first guess spreads the clip over the text by spoken weight. Then the
// pauses actually present in the audio are pinned to the punctuation that
// caused them (sentence breaks first, commas second), so the guess is only
// ever interpolated across one phrase rather than the whole clip.
function speechMap(text, voiceDur, pauses) {
  const weights = speechWeights(text);
  const cum = new Float64Array(text.length + 1);
  for (let i = 0; i < text.length; i++) cum[i + 1] = cum[i] + weights[i];
  const total = cum[text.length];

  let anchors = [[0, 0], [total, voiceDur]];
  const timeOf = (w) => {
    let k = 1;
    while (k < anchors.length - 1 && w > anchors[k][0]) k++;
    const [w0, t0] = anchors[k - 1];
    const [w1, t1] = anchors[k];
    return w1 === w0 ? t0 : lerp(t0, t1, (w - w0) / (w1 - w0));
  };

  const interior = pauses.filter((p) => p.start > 0.05 && p.end < voiceDur - 0.05);
  const marks = pauseMarks(text);
  let pinned = 0;
  if (interior.length > 0) {
    for (const [minStrength, tolerance] of [[0.8, Math.max(1, voiceDur * 0.08)], [0, 0.6]]) {
      const candidates = marks.filter((mk) => mk.strength >= minStrength);
      const estimate = candidates.map((mk) => (timeOf(cum[mk.index]) + timeOf(cum[mk.index + 1])) / 2);
      const pairs = matchPauses(candidates, estimate, interior, tolerance);
      const next = new Map([[0, 0], [total, voiceDur]]);
      for (const [mark, pause] of pairs) {
        next.set(cum[mark.index], pause.start);
        next.set(cum[mark.index + 1], pause.end);
      }
      // Keep the map strictly increasing in both text and time.
      const sorted = [...next.entries()].sort((a, b) => a[0] - b[0]);
      anchors = [];
      for (const point of sorted) {
        if (anchors.length === 0 || point[1] > anchors[anchors.length - 1][1] || point[0] === total) anchors.push(point);
      }
      pinned = pairs.length;
    }
  }
  return { timeAt: (index) => timeOf(cum[index]), pinned };
}

// Resolve { name: 'phrase' | ['phrase', offsetSeconds] } to scene-local seconds.
function resolveCues(scene, voiceStart, voiceDur, pauses) {
  const text = scene.transcript;
  const map = speechMap(text, voiceDur, pauses);
  const out = {};
  for (const [name, spec] of Object.entries(scene.cues || {})) {
    const [phrase, offset] = Array.isArray(spec) ? spec : [spec, 0];
    const at = text.indexOf(phrase);
    if (at < 0) throw new Error(`Scene "${scene.id}": cue "${name}" phrase not in transcript: "${phrase}"`);
    out[name] = voiceStart + map.timeAt(at) + offset;
  }
  out.voiceStart = voiceStart;
  out.voiceEnd = voiceStart + voiceDur;
  return { cue: out, pinned: map.pinned };
}

// Seconds of the running time that are not narration (leads, tails, outro).
export const overheadSeconds = (sceneCount) => sceneCount * (TIMING.lead + TIMING.tail) + TIMING.outro;

// `voiceDurations[i]` is the measured length of scene i's narration (seconds);
// `pauses[i]` (optional) lists the silences detected inside that clip. With a
// `targetSeconds`, any time left over is shared out as hold after each scene.
export function buildTimeline(scenes, voiceDurations, pauses = [], { targetSeconds = null } = {}) {
  const natural = voiceDurations.map(
    (d, i) => TIMING.lead + d + TIMING.tail + (i === voiceDurations.length - 1 ? TIMING.outro : 0),
  );
  const naturalTotal = natural.reduce((a, b) => a + b, 0);
  // Short of the target? Share the spare time out as extra hold after each
  // voiceover, so the film still lands exactly on the target length.
  const spare = targetSeconds ? Math.max(0, targetSeconds - naturalTotal) : 0;
  const voiceTotal = voiceDurations.reduce((a, b) => a + b, 0);

  const entries = [];
  let clock = 0;
  let frameCursor = 0;
  scenes.forEach((scene, index) => {
    const voiceDur = voiceDurations[index];
    clock += natural[index] + spare * (voiceDur / voiceTotal);
    const endFrame = Math.round(clock * FPS);
    const frames = endFrame - frameCursor;
    const dur = frames / FPS;
    const { cue, pinned } = resolveCues(scene, TIMING.lead, voiceDur, pauses[index] || []);
    entries.push({
      scene,
      index,
      startFrame: frameCursor,
      frames,
      start: frameCursor / FPS,
      dur,
      voiceDur,
      cue,
      pinned,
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
