// Residential map 1/9 — the ground rules: Articles 100, 110 and 200.
// From the pole to the last receptacle, then into the mechanical room:
// definitions, working space in front of the panel, the grounded conductor.

import { P, FONT } from '../../config.js';
import { prog, tween, easeInOutCubic, easeOutCubic } from '../../easing.js';
import { neon, glow, label, TAU } from '../../gfx.js';
import { chapter, win, dim, pin } from '../../house/chapter.js';
import { PANEL, GROUND, FT, DEV, WH, zoomKit } from '../../house/world.js';

// 110.26(A): 30 in wide, 36 in deep (0–150 V to ground), 6½ ft high — or the
// height of the equipment if that is taller.
function workingSpace(ctx, cam, p) {
  if (p <= 0) return;
  const { k } = zoomKit(cam.zoom);
  const e = easeInOutCubic(p);
  const cx = PANEL.x + PANEL.w / 2;
  const half = (30 / 12) * FT * 0.5;
  const top = Math.min(GROUND - 6.5 * FT, PANEL.y);
  const depth = 3 * FT * e;
  const ox = -depth * 0.55;
  const oy = depth * 0.38;
  const back = [[cx - half, GROUND], [cx - half, top], [cx + half, top], [cx + half, GROUND]];
  const front = back.map(([x, y]) => [x + ox, y + oy]);
  ctx.save();
  ctx.fillStyle = `rgba(0,229,255,${0.1 * e})`;
  ctx.beginPath();
  front.forEach(([x, y], i) => (i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
  ctx.closePath();
  ctx.fill();
  ctx.restore();
  neon(ctx, [...back, back[0]], P.cyan, 1.6 * k, { alpha: 0.6 * e, coreAlpha: 0.3 });
  neon(ctx, [...front, front[0]], P.cyan, 2.2 * k, { alpha: e, coreAlpha: 0.5 });
  back.forEach((pt, i) => neon(ctx, [pt, front[i]], P.cyan, 1.6 * k, { alpha: 0.8 * e, coreAlpha: 0.3 }));
  const lp = prog(p, 0.55, 0.45);
  dim(ctx, cam, [back[1][0], top - 14], [back[2][0], top - 14], '30 IN', lp, P.cyan, { dy: -18 });
  dim(ctx, cam, [back[3][0] + 12, GROUND - 4], [front[3][0] + 12, GROUND - 4 + oy], '36 IN', lp, P.cyan, { dx: 34, dy: 6 });
  dim(ctx, cam, [front[0][0] - 14, front[0][1]], [front[1][0] - 14, front[1][1]], '6½ FT', lp, P.cyan, { dx: -30 });
}

// "Continuous load": a clock that sweeps three hours over the water heater.
function continuousClock(ctx, cam, t, p) {
  if (p <= 0) return;
  const { k, ts } = zoomKit(cam.zoom);
  const cx = WH.x + WH.w / 2;
  const cy = WH.y + 58;
  const r = 24 * k * 1.4;
  glow(ctx, cx, cy, r * 3, P.copper, 0.4 * p);
  ctx.save();
  ctx.globalAlpha = p;
  ctx.fillStyle = 'rgba(6,4,18,0.85)';
  ctx.beginPath();
  ctx.arc(cx, cy, r * 1.15, 0, TAU);
  ctx.fill();
  ctx.strokeStyle = P.copper;
  ctx.lineWidth = 2.4 * k;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, TAU);
  ctx.stroke();
  const sweep = easeInOutCubic(prog(t, 0, 1.4)) * TAU * 0.25;
  ctx.fillStyle = 'rgba(217,119,54,0.35)';
  ctx.beginPath();
  ctx.moveTo(cx, cy);
  ctx.arc(cx, cy, r * 0.92, -Math.PI / 2, -Math.PI / 2 + sweep);
  ctx.closePath();
  ctx.fill();
  ctx.restore();
  label(ctx, '3 HR+', cx, cy + r + ts(20), { family: FONT.mono, weight: 800, size: ts(15), align: 'center', color: P.copper, alpha: p });
}

export default chapter({
  id: 'ground-rules',
  part: 1,
  name: 'THE GROUND RULES',
  title: 'THE GROUND RULES',
  kicker: 'ART. 100 · 110 · 200',
  transition: 'iris',
  transcript:
    "Let's prove it on one house, from the utility pole to the last receptacle. " +
    'Three articles govern everything else. Article 100 defines the words, like continuous load: three hours or more. ' +
    "That one definition drives every 125 percent calculation you'll make. " +
    'Article 110 says install equipment per its listing, respect terminal temperature ratings, ' +
    'and keep thirty inches wide and three feet clear in front of the panel. ' +
    "Article 200 marks the grounded conductor white or gray, so whoever opens that box next knows exactly what they're holding.",
  cues: {
    prove: "Let's prove it",
    pole: 'from the utility pole',
    last: 'the last receptacle',
    three: 'Three articles',
    a100: 'Article 100',
    cont: 'continuous load',
    drives: 'That one definition',
    a110: 'Article 110',
    listing: 'per its listing',
    terminal: 'terminal temperature',
    clear: 'thirty inches wide',
    a200: 'Article 200',
    white: 'white or gray',
    holding: 'exactly what',
  },
  codes: (c) => [
    [0, 'NFPA 70', 'THE RESIDENTIAL MAP'],
    [c.a100, 'ARTICLE 100', 'DEFINITIONS'],
    [c.a110, 'ARTICLE 110', 'REQUIREMENTS FOR INSTALLATIONS'],
    [c.clear, '110.26(A)', 'WORKING SPACE'],
    [c.a200, 'ARTICLE 200', 'USE + ID OF GROUNDED CONDUCTORS'],
  ],
  shots: (c) => [
    { at: 0, x: 1620, y: 1310, zoom: 0.5 },
    { at: c.pole - 0.25, dur: 0.9, x: 240, y: 1190, zoom: 0.95 },
    { at: c.last - 0.3, dur: 1.5, x: 2420, y: 1420, zoom: 1.0 },
    { at: c.three - 0.15, dur: 1.0, x: 780, y: 1380, zoom: 1.25 },
    { at: c.a110 - 0.1, dur: 0.9, x: 700, y: 1395, zoom: 1.6 },
    { at: c.a200 - 0.15, dur: 0.8, x: 650, y: 1368, zoom: 2.7 },
  ],
  focus: (t, c) => ({
    house: win(t, 0.4, c.pole - 0.2),
    service: win(t, c.pole - 0.2, c.last),
    livingRecep: win(t, c.last, c.three + 0.4),
    living: win(t, c.last, c.three + 0.4),
    panel: win(t, c.three),
    wh: win(t, c.cont, c.a110),
    neutral: win(t, c.white - 0.2),
  }),
  cards: (c) => [
    {
      at: c.a100, num: 'ART. 100', title: 'DEFINITIONS', accent: P.cyan,
      lines: ['CONTINUOUS LOAD: MAX CURRENT', 'FOR 3 HOURS OR MORE', '→ 125% · 210.20 · 422.13 · 424.3'],
    },
    {
      at: c.a110, num: 'ART. 110', title: 'GENERAL REQUIREMENTS', accent: P.yellow,
      lines: ['110.3(B) INSTALL PER THE LISTING', '110.14(C) 60°C / 75°C TERMINALS', '110.26 30" W × 36" D × 6½ FT'],
    },
    {
      at: c.a200, num: 'ART. 200', title: 'THE GROUNDED CONDUCTOR', accent: P.white,
      lines: ['200.6 WHITE · GRAY · 3 WHITE STRIPES', '200.7 RE-IDENTIFY IF USED AS A HOT'],
    },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    workingSpace(ctx, cam, tween(t, c.clear - 0.2, 1.1, easeOutCubic));
    continuousClock(ctx, cam, t - c.cont, win(t, c.cont, c.a110));
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.085, PANEL.y + PANEL.h * 0.55], 'NEUTRAL BAR · WHITE', win(t, c.white), P.white, { dx: -150, dy: -40, align: 'right' });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.5, PANEL.y + 18], 'LISTED · LABELED', win(t, c.listing, c.clear), P.yellow, { dy: -90 });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.5, PANEL.y + PANEL.h * 0.5], '60°C / 75°C LUGS', win(t, c.terminal, c.clear), P.yellow, { dx: 170, dy: -70, align: 'left' });
    pin(ctx, cam, DEV.livingRecep, 'THE LAST RECEPTACLE', win(t, c.last + 0.5, c.three), P.cyan, { dy: -80 });
  },
});
