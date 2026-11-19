// Residential map 9/9 — how it all intertwines. One water heater circuit is
// traced through seven articles as a chain; then every article in the map
// appears as a constellation with the hand-offs between them drawn in.

import { P, FONT } from '../../config.js';
import { clamp, lerp, prog, tween, easeOutBack, easeOutCubic, easeInCubic, easeInOutCubic } from '../../easing.js';
import { TAU, rgba, glow, glass, neon, label, kinetic, typed, chromeText } from '../../gfx.js';
import { chapter, win } from '../../house/chapter.js';

const CHAIN = [
  { cue: 'n100', num: '100', title: 'CONTINUOUS LOAD', note: '3 HOURS OR MORE → 125%' },
  { cue: 'n422', num: '422', title: 'WATER HEATER', note: '18.75 A × 125% = 23.4 A' },
  { cue: 'n240', num: '240', title: 'THE BREAKER', note: '30 A · #10 Cu · 240.4(D)' },
  { cue: 'n310', num: '310·110', title: 'CONDUCTOR + TERMINALS', note: '#10 Cu AT 60°C = 30 A' },
  { cue: 'n334', num: '334', title: 'NM-B CABLE', note: '10/2 · FINAL AMPACITY AT 60°C' },
  { cue: 'n250', num: '250', title: 'EQUIPMENT GROUND', note: 'T250.122: 30 A → #10 Cu' },
  { cue: 'n314', num: '314', title: 'THE BOX', note: '#10 AWG = 2.5 in³ EACH' },
];

const RING = [
  '230', '338', '220', '250', '200', '240', '210', '300', '334', '320', '330', '340',
  '314', '404', '406', '410', '422', '424', '430', '225', 'T8', '680', '725', '518',
];
const LINKS = [
  ['220', '230'], ['220', '210'], ['220', '422'], ['220', '424'], ['230', '338'], ['230', '240'], ['230', '250'], ['230', '200'],
  ['240', '210'], ['240', '430'], ['240', '422'], ['240', '424'], ['240', '225'],
  ['250', '200'], ['250', '225'], ['250', '680'], ['250', '314'], ['250', '300'],
  ['225', '340'], ['225', 'T8'], ['210', 'T8'],
  ['300', '334'], ['300', '320'], ['300', '330'], ['300', '338'], ['300', '340'], ['300', '314'], ['300', '725'],
  ['334', '518'], ['320', '518'], ['330', '518'],
  ['314', '404'], ['314', '406'], ['314', '410'],
  ['210', '406'], ['210', '404'], ['210', '410'], ['210', '680'],
  ['422', '430'], ['680', '430'], ['680', '406'], ['424', '422'],
];
const CENTER = { x: 960, y: 430, rx: 760, ry: 300 };
const POS = Object.fromEntries(
  RING.map((id, i) => {
    const a = Math.PI + (i * TAU) / RING.length;
    return [id, [CENTER.x + Math.cos(a) * CENTER.rx, CENTER.y + Math.sin(a) * CENTER.ry]];
  }),
);
POS['100'] = [CENTER.x - 70, CENTER.y];
POS['110'] = [CENTER.x + 70, CENTER.y];

function node(ctx, chrome, x, y, r, text, p, hub = false) {
  if (p <= 0) return;
  const e = easeOutBack(clamp(p));
  ctx.save();
  ctx.translate(x, y);
  ctx.scale(e, e);
  glow(ctx, 0, 0, r * 2.4, hub ? P.yellow : P.cyan, 0.3);
  ctx.beginPath();
  ctx.arc(0, 0, r, 0, TAU);
  ctx.fillStyle = 'rgba(6,4,20,0.94)';
  ctx.fill();
  ctx.strokeStyle = chrome.pattern(ctx, hub ? 'gold' : 'holo', 1.2, 0, 0);
  ctx.lineWidth = hub ? 5 : 3.5;
  ctx.stroke();
  label(ctx, text, 0, r * 0.22, {
    family: FONT.mono, weight: 800, size: text.length > 3 ? r * 0.42 : r * 0.62, align: 'center', color: hub ? P.yellow : P.white,
  });
  ctx.restore();
}

function drawChain(ctx, view) {
  const { t, c, chrome } = view;
  const alpha = win(t, c.trace - 0.1, c.hand - 0.3, 0.45, 0.4);
  if (alpha <= 0) return;
  const x = 1290;
  const y0 = 150;
  const step = 112;
  ctx.save();
  ctx.globalAlpha = alpha;
  glass(ctx, chrome, x - 70, y0 - 70, 1880 - (x - 70), CHAIN.length * step + 30, {
    r: 18, border: 'holo', borderWidth: 1.6, fill: 'rgba(5,4,20,0.86)', glowColor: P.magenta, glowAlpha: 0.08,
  });
  CHAIN.forEach((n, i) => {
    const age = t - c[n.cue];
    if (age <= 0) return;
    const y = y0 + i * step;
    if (i > 0) {
      const draw = easeInOutCubic(prog(age, 0, 0.45));
      neon(ctx, [[x, y - step + 34], [x, lerp(y - step + 34, y - 34, draw)]], P.cyan, 3, { coreAlpha: 0.7 });
      if (draw < 1) glow(ctx, x, lerp(y - step + 34, y - 34, draw), 30, P.cyan, 0.9);
    }
    node(ctx, chrome, x, y, 34, n.num, prog(age, 0.1, 0.5), i === 0);
    const tp = tween(age, 0.2, 0.4, easeOutCubic);
    label(ctx, n.title, x + 60, y - 4, { family: FONT.display, weight: 700, size: 21, color: P.white, alpha: tp, spacing: 1 });
    label(ctx, typed(n.note, tween(age, 0.35, 0.5, easeOutCubic)), x + 60, y + 24, {
      family: FONT.mono, weight: 700, size: 16, color: P.yellow, alpha: tp, spacing: 0.5,
    });
  });
  ctx.restore();
}

function drawWeb(ctx, view) {
  const { t, T, c, chrome } = view;
  const age = t - c.hand;
  if (age <= -0.3) return;
  const veil = easeOutCubic(prog(age, -0.3, 0.6));
  ctx.fillStyle = `rgba(3,2,12,${0.62 * veil})`;
  ctx.fillRect(0, 0, 1920, 966);
  if (age <= 0) return;
  const sys = easeOutCubic(prog(t, c.system - 0.2, 0.6));
  // Hub spokes: Articles 100 and 110 apply to everything.
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  for (const id of RING) {
    for (const hub of ['100', '110']) {
      const p = easeInOutCubic(prog(age, 0.3, 1.0));
      const [x0, y0] = POS[hub];
      const [x1, y1] = POS[id];
      ctx.strokeStyle = rgba(P.yellow, 0.05 + 0.06 * sys);
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(x0, y0);
      ctx.lineTo(lerp(x0, x1, p), lerp(y0, y1, p));
      ctx.stroke();
    }
  }
  ctx.restore();
  LINKS.forEach(([a, b], i) => {
    const p = easeInOutCubic(prog(age, 0.4 + i * 0.03, 0.7));
    if (p <= 0) return;
    const [x0, y0] = POS[a];
    const [x1, y1] = POS[b];
    // Gentle bow so links read as orbits, not a wire mesh.
    const mx = (x0 + x1) / 2 + (CENTER.x - (x0 + x1) / 2) * 0.25;
    const my = (y0 + y1) / 2 + (CENTER.y - (y0 + y1) / 2) * 0.25;
    const pts = [];
    for (let s = 0; s <= 16; s++) {
      const u = (s / 16) * p;
      pts.push([(1 - u) * (1 - u) * x0 + 2 * (1 - u) * u * mx + u * u * x1, (1 - u) * (1 - u) * y0 + 2 * (1 - u) * u * my + u * u * y1]);
    }
    neon(ctx, pts, i % 3 === 0 ? P.cyan : i % 3 === 1 ? P.violet : P.magenta, 1.8, { alpha: 0.55 + 0.35 * sys, coreAlpha: 0.3, halo: 0.6 });
    if (sys > 0.05) {
      const u = easeInOutCubic((T * 0.4 + i * 0.137) % 1);
      const px = (1 - u) * (1 - u) * x0 + 2 * (1 - u) * u * mx + u * u * x1;
      const py = (1 - u) * (1 - u) * y0 + 2 * (1 - u) * u * my + u * u * y1;
      glow(ctx, px, py, 20, P.cyan, 0.8 * sys);
    }
  });
  RING.forEach((id, i) => node(ctx, chrome, ...POS[id], 30, id, prog(age, 0.1 + i * 0.045, 0.45)));
  node(ctx, chrome, ...POS['100'], 42, '100', prog(age, 0.2, 0.5), true);
  node(ctx, chrome, ...POS['110'], 42, '110', prog(age, 0.3, 0.5), true);

  const stackOut = 1 - easeInCubic(prog(t, c.system - 0.3, 0.3));
  if (stackOut > 0 && t > c.stack - 0.1) {
    ctx.save();
    ctx.globalAlpha = stackOut;
    label(ctx, 'NOT A STACK OF RULES', 960, 860, { family: FONT.display, weight: 700, size: 40, align: 'center', color: P.steel, spacing: 4, alpha: tween(t, c.stack - 0.1, 0.4) });
    ctx.restore();
  }
  if (t > c.system) {
    kinetic(ctx, chrome, 'A SYSTEM YOU CAN SEE', 960, 878, t - c.system, { size: 70, glowColor: P.cyan, spacing: 2, stagger: 0.03 });
  }
}

export default chapter({
  id: 'intertwined',
  part: 9,
  name: 'HOW IT ALL INTERTWINES',
  title: 'HOW IT INTERTWINES',
  kicker: 'ONE CIRCUIT · SEVEN ARTICLES',
  glow: P.magenta,
  transcript:
    "Here's the secret: no article works alone. Trace that one water heater circuit. " +
    'Article 100 calls it continuous. 422 adds twenty-five percent. 240 picks the breaker. ' +
    "310 and 110 check the conductor and its terminals. 334 sets the cable's limits, 250 sizes its ground, " +
    'and 314 makes room for it in the box. Learn how they hand off to each other, ' +
    'and the code stops being a stack of rules. It becomes a system you can see.',
  cues: {
    secret: "Here's the secret",
    alone: 'no article works alone',
    trace: 'Trace that one',
    n100: 'Article 100 calls',
    n422: '422 adds',
    n240: '240 picks',
    n310: '310 and 110',
    n334: '334 sets',
    n250: '250 sizes',
    n314: '314 makes room',
    hand: 'hand off',
    stack: 'stack of rules',
    system: 'It becomes a system',
  },
  codes: (c) => [
    [0, 'NFPA 70', 'NO ARTICLE WORKS ALONE'],
    [c.n100, 'ARTICLE 100', 'CONTINUOUS LOAD'],
    [c.n422, '422.13', 'WATER HEATER · 125%'],
    [c.n240, '240.4(D)', '#10 Cu → 30 A'],
    [c.n310, 'TABLE 310.16', '#10 Cu · 60°C COLUMN = 30 A'],
    [c.n334, '334.80', 'NM-B · 60°C AMPACITY'],
    [c.n250, 'TABLE 250.122', '30 A OCPD → #10 Cu EGC'],
    [c.n314, 'TABLE 314.16(B)', '#10 AWG = 2.5 in³'],
    [c.hand, 'NFPA 70', 'THE RESIDENTIAL CODE MAP'],
  ],
  shots: (c) => [
    { at: 0, x: 1960, y: 1340, zoom: 0.42, sx: 960 },
    { at: c.trace - 0.3, dur: 1.0, x: 790, y: 1370, zoom: 1.55, sx: 560 },
    { at: c.hand - 0.4, dur: 1.2, x: 1960, y: 1340, zoom: 0.42, sx: 960 },
  ],
  focus: (t, c) => ({
    house: win(t, 0.3, c.trace),
    wh: win(t, c.trace - 0.1),
    panel: win(t, c.n240 - 0.1, c.hand),
    ratings: [null, { text: '30', color: P.copper, f: win(t, c.n240, c.hand) }, null, { text: '30', color: P.copper, f: win(t, c.n240, c.hand) }],
    groundbar: win(t, c.n250, c.hand),
  }),
  overlay(ctx, view) {
    const { t, c, chrome } = view;
    if (t > c.alone - 0.2 && t < c.trace + 0.3) {
      const a = win(t, c.alone - 0.2, c.trace - 0.1, 0.4, 0.35);
      ctx.save();
      ctx.globalAlpha = a;
      chromeText(ctx, chrome, 'NO ARTICLE WORKS ALONE', 960, 880, { size: 58, glowColor: P.magenta, spacing: 2 });
      ctx.restore();
    }
    drawChain(ctx, view);
    drawWeb(ctx, view);
  },
});
