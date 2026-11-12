// Scene 5 — Saving Money & Commanding Respect.
// Twin meters (profit and safety) flank a wire-sizing comparison, then the
// Code book melts into a shield: DON'T JUST INSTALL. MASTER THE CODE.

import { P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeOutExpo,
} from '../easing.js';
import {
  TAU, rgba, glow, neon, tube, chromeBlob, chromeText, kinetic, label, chip, glass, arcPoints,
  boltPath, verdict, money, typed, quadPoints,
} from '../gfx.js';
import { moireRings, sunburst } from '../cosmos.js';

const A0 = (5 * Math.PI) / 6; // gauge sweep: 150° round to 390°
const SWEEP = (4 * Math.PI) / 3;

// Evenly re-space a closed polygon so two outlines can be morphed point-for-point.
function resample(pts, n) {
  const loop = [...pts, pts[0]];
  const seg = [];
  let total = 0;
  for (let i = 1; i < loop.length; i++) {
    const d = Math.hypot(loop[i][0] - loop[i - 1][0], loop[i][1] - loop[i - 1][1]);
    seg.push(d);
    total += d;
  }
  const out = [];
  let k = 0;
  let acc = 0;
  for (let i = 0; i < n; i++) {
    const target = (i / n) * total;
    while (k < seg.length - 1 && acc + seg[k] < target) acc += seg[k++];
    const u = seg[k] === 0 ? 0 : (target - acc) / seg[k];
    out.push([lerp(loop[k][0], loop[k + 1][0], u), lerp(loop[k][1], loop[k + 1][1], u)]);
  }
  return out;
}

// Both outlines start at top-centre and run clockwise.
const BOOK_SHAPE = resample(
  [[0, -1], [0.72, -1], [0.78, -0.94], [0.78, 0.94], [0.72, 1], [-0.72, 1], [-0.78, 0.94], [-0.78, -0.94], [-0.72, -1]],
  120,
);
const SHIELD_SHAPE = resample(
  [
    [0, -1.06], [1, -0.9], [1, 0.02],
    ...quadPoints(1, 0.02, 0.96, 0.78, 0, 1.2, 16).slice(1),
    ...quadPoints(0, 1.2, -0.96, 0.78, -1, 0.02, 16).slice(1),
    [-1, -0.9],
  ],
  120,
);

function traceEmblem(ctx, morph, size, inset = 1) {
  ctx.beginPath();
  for (let i = 0; i < BOOK_SHAPE.length; i++) {
    const x = lerp(BOOK_SHAPE[i][0], SHIELD_SHAPE[i][0], morph) * size * inset;
    const y = lerp(BOOK_SHAPE[i][1], SHIELD_SHAPE[i][1], morph) * size * inset;
    if (i === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  ctx.closePath();
}

function gauge(ctx, s, cx, cy, r, value, o) {
  const { T, chrome } = s;
  const { zones, readout, caption, accent, intro } = o;
  const e = easeOutBack(clamp(intro));
  if (e <= 0) return;
  ctx.save();
  ctx.translate(cx, cy);
  ctx.scale(e, e);
  glow(ctx, 0, 0, r * 1.5, accent, 0.16);
  moireRings(ctx, 0, 0, T, { count: 12, spacing: 11, inner: r * 0.3, alpha: 0.2, drift: 6, color: accent, width: 1.2 });
  // Dial face.
  ctx.beginPath();
  ctx.arc(0, 0, r - 12, 0, TAU);
  ctx.fillStyle = 'rgba(5,4,18,0.72)';
  ctx.fill();
  // Coloured zones.
  zones.forEach(([from, to, color]) => {
    neon(ctx, arcPoints(0, 0, r - 44, A0 + SWEEP * from + 0.02, A0 + SWEEP * to - 0.02, 26), color, 9, {
      alpha: value >= from ? 1 : 0.35, coreAlpha: 0, halo: value >= from ? 1 : 0.3,
    });
  });
  // Ticks.
  for (let i = 0; i <= 24; i++) {
    const a = A0 + (SWEEP * i) / 24;
    const major = i % 4 === 0;
    const r0 = r - (major ? 84 : 74);
    const r1 = r - 62;
    ctx.strokeStyle = rgba(P.white, major ? 0.9 : 0.45);
    ctx.lineWidth = major ? 3 : 1.5;
    ctx.beginPath();
    ctx.moveTo(Math.cos(a) * r0, Math.sin(a) * r0);
    ctx.lineTo(Math.cos(a) * r1, Math.sin(a) * r1);
    ctx.stroke();
  }
  // Chrome bezel.
  tube(ctx, chrome, arcPoints(0, 0, r, 0, TAU, 72), 22, { variant: 'chrome', texScale: 2.4 });
  // Needle.
  const a = A0 + SWEEP * clamp(value, -0.03, 1.03);
  const nx = Math.cos(a) * (r - 58);
  const ny = Math.sin(a) * (r - 58);
  glow(ctx, nx, ny, 50, accent, 0.7);
  tube(ctx, chrome, [[-Math.cos(a) * 26, -Math.sin(a) * 26], [nx, ny]], 9, { variant: 'holo', glowColor: accent });
  chromeBlob(ctx, chrome, 0, 0, 24, T * 2, { variant: 'chrome', glowColor: null, wobble: 0.05 });
  // Read-out.
  chromeText(ctx, chrome, readout, 0, r * 0.52, { size: r * 0.25, glowColor: accent, glowAlpha: 0.7 });
  label(ctx, caption, 0, r * 0.52 + 30, { family: FONT.mono, weight: 800, size: 15, align: 'center', color: accent, spacing: 2.5 });
  ctx.restore();
}

const SIZES = [
  { awg: '#14 AWG', y: 286, width: 9, note: 'UNDER-SIZED · OVERHEATS', color: P.red, variant: 'red' },
  { awg: '#10 AWG', y: 426, width: 16, note: 'ENGINEERED · 32 A', color: P.green, variant: 'copper' },
  { awg: '#6 AWG', y: 566, width: 30, note: 'FEAR-SIZED · 2.5× THE COPPER', color: P.yellow, variant: 'copper' },
];

export default {
  id: 'master-the-code',
  name: 'SAVE MONEY · COMMAND RESPECT',
  transcript:
    'And yes, knowing the code saves serious money. You stop over-buying oversized copper out of fear, ' +
    'you eliminate costly tear-outs, and you pass inspections on the first walk. More importantly, ' +
    "you protect lives and property. Don't just be an installer—master the code.",
  storyboardSeconds: 18,
  cues: {
    saves: 'saves serious money',
    over: 'You stop over-buying',
    fear: 'out of fear',
    tear: 'you eliminate costly',
    pass: 'you pass inspections',
    protect: 'you protect lives',
    dont: "Don't just be",
    master: 'master the code',
  },
  hud(c) {
    return {
      years: [],
      codes: [
        [0.2, 'TABLE 310.16', 'RIGHT-SIZED CONDUCTORS'],
        [c.pass, 'ARTICLE 90.4', 'APPROVED BY THE AHJ'],
        [c.protect, 'ARTICLE 90.2(A)', 'PRACTICAL SAFEGUARDING'],
        [c.master, 'NFPA 70', 'MASTER THE CODE'],
      ],
    };
  },

  draw(ctx, s) {
    const { t, T, chrome, cosmos, c } = s;
    cosmos.draw(ctx, T, 'aurum');

    const fin = c.dont - 0.5;
    const finale = tween(t, fin, 0.55, easeInOutCubic);

    // ------------------------------------------------- act one: the meters
    if (finale < 1) {
      ctx.save();
      ctx.globalAlpha = 1 - finale;
      ctx.translate(960, 470);
      ctx.scale(1 - 0.25 * finale, 1 - 0.25 * finale);
      ctx.translate(-960, -470);

      kinetic(ctx, chrome, 'SAVE MONEY. COMMAND RESPECT.', 960, 128, t - 0.3, { size: 54, glowColor: P.yellow, spacing: 3 });

      // Profit meter: from bleeding to protected.
      const profit = lerp(0.1, 0.9, easeOutBack(prog(t, c.saves, 0.9)));
      const saved = 4500 * tween(t, c.saves, 1.3, easeInOutCubic);
      gauge(ctx, s, 380, 430, 214, profit + Math.sin(T * 7) * 0.006, {
        zones: [[0, 0.33, P.red], [0.33, 0.66, P.yellow], [0.66, 1, P.green]],
        readout: money(saved), caption: 'REWORK AVOIDED', accent: P.yellow, intro: prog(t, 0.2, 0.6),
      });
      label(ctx, 'PROFIT', 380, 690, { family: FONT.display, weight: 900, size: 30, align: 'center', color: P.yellow, spacing: 6, alpha: tween(t, 0.6, 0.4, easeOutCubic), glowColor: P.yellow });

      // Safety meter: first-walk pass, then the thing that matters most.
      const safeA = easeOutBack(prog(t, c.pass, 0.8));
      const safeB = easeOutBack(prog(t, c.protect, 0.8));
      const safety = lerp(lerp(0.2, 0.72, safeA), 1, safeB);
      gauge(ctx, s, 1540, 430, 214, safety + Math.sin(T * 7 + 2) * 0.006, {
        zones: [[0, 0.33, P.red], [0.33, 0.66, P.cyan], [0.66, 1, P.green]],
        readout: `${Math.round(clamp(safety) * 100)}%`,
        caption: safeB > 0.5 ? 'LIVES + PROPERTY' : 'FIRST-WALK PASS', accent: P.cyan, intro: prog(t, 0.35, 0.6),
      });
      label(ctx, 'SAFETY', 1540, 690, { family: FONT.display, weight: 900, size: 30, align: 'center', color: P.cyan, spacing: 6, alpha: tween(t, 0.75, 0.4, easeOutCubic), glowColor: P.cyan });

      // Wire sizing: under, right, over.
      const head = tween(t, c.over - 0.1, 0.4, easeOutCubic);
      label(ctx, 'RIGHT-SIZE THE COPPER', 960, 214, { family: FONT.mono, weight: 800, size: 20, align: 'center', color: P.copper, spacing: 4, alpha: head });
      const pick = tween(t, c.fear - 0.1, 0.65, easeInOutCubic);
      const frameIn = easeOutBack(prog(t, c.over + 0.55, 0.45));
      if (frameIn > 0) {
        const fy = lerp(SIZES[2].y, SIZES[1].y, pick);
        ctx.save();
        ctx.translate(960, fy);
        ctx.scale(frameIn, frameIn);
        glass(ctx, chrome, -262, -58, 524, 116, {
          r: 20, border: pick > 0.5 ? 'green' : 'gold', borderWidth: 3, fill: 'rgba(10,8,30,0.55)',
          glowColor: pick > 0.5 ? P.green : P.yellow, glowAlpha: 0.22,
        });
        ctx.restore();
      }
      SIZES.forEach((w, i) => {
        const pull = tween(t, c.over + i * 0.14, 0.7, easeInOutCubic);
        if (pull <= 0) return;
        const x0 = 728;
        const x1 = lerp(x0, 930, pull);
        if (i === 0) glow(ctx, 830, w.y, 150, P.red, 0.25 + 0.15 * Math.sin(T * 8));
        tube(ctx, chrome, [[x0, w.y], [x1, w.y]], w.width, { variant: w.variant, cap: 'butt' });
        // Cut end showing the conductor cross-section.
        ctx.beginPath();
        ctx.arc(x1, w.y, w.width * 0.62, 0, TAU);
        ctx.fillStyle = chrome.pattern(ctx, w.variant, 0.8, x1, w.y);
        ctx.fill();
        ctx.strokeStyle = 'rgba(255,255,255,0.6)';
        ctx.lineWidth = 1.5;
        ctx.stroke();
        label(ctx, w.awg, 976, w.y - 2, { family: FONT.display, weight: 700, size: 27, color: P.white, alpha: pull, spacing: 1 });
        label(ctx, w.note, 976, w.y + 26, { family: FONT.mono, weight: 700, size: 15, color: w.color, alpha: pull, spacing: 1 });
      });
      verdict(ctx, 1186, SIZES[1].y, 50, t - (c.fear + 0.5), true);
      const less = easeOutBack(prog(t, c.fear + 0.7, 0.45));
      if (less > 0) chip(ctx, chrome, '60% LESS COPPER THAN #6', 960, 668, { size: 20, color: P.green, align: 'center', border: 'green', scale: less });

      // Outcome chips.
      const outcomes = [
        [c.tear, `TEAR-OUTS: ${Math.round(lerp(3, 0, tween(t, c.tear, 0.8, easeInOutCubic)))}`, 380, P.yellow, 'gold'],
        [c.pass, 'PASSED · FIRST WALK', 960, P.green, 'green'],
        [c.protect, 'LIVES + PROPERTY PROTECTED', 1540, P.cyan, 'cyan'],
      ];
      for (const [at, text, x, color, border] of outcomes) {
        const pop = easeOutBack(prog(t, at, 0.45));
        if (pop > 0) chip(ctx, chrome, text, x, 790, { size: 23, color, align: 'center', border, scale: pop });
      }
      ctx.restore();
    }

    // -------------------------------------------- act two: master the code
    if (finale > 0) {
      const ex = 960;
      const ey = 338;
      const morphAt = Math.max(fin + 0.75, c.master - 1.0);
      const morph = tween(t, morphAt, 0.95, easeInOutCubic);
      const arrive = easeOutBack(prog(t, fin + 0.2, 0.6));
      const power = tween(t, c.master, 0.8, easeOutCubic);

      sunburst(ctx, ex, ey, T, { alpha: (0.1 + 0.16 * power) * finale, color: P.violet, accent: P.yellow, wedges: 40, twist: 1.3 });
      moireRings(ctx, ex, ey, T, { count: 40, spacing: 20, inner: 190, alpha: (0.14 + 0.2 * power) * finale, drift: 16, color: P.cyan });

      // Shockwave as the last line lands.
      const boom = prog(t, c.master, 1.0);
      if (boom > 0 && boom < 1) {
        const out = easeOutExpo(boom);
        glow(ctx, ex, ey, 300 + 900 * out, '#FFFFFF', 0.5 * (1 - boom));
        ctx.save();
        ctx.globalCompositeOperation = 'lighter';
        for (let k = 0; k < 3; k++) {
          ctx.strokeStyle = rgba([P.cyan, P.magenta, P.yellow][k], 0.85 * (1 - boom));
          ctx.lineWidth = 7 - k * 2;
          ctx.beginPath();
          ctx.arc(ex, ey, 150 + out * (640 + k * 170), 0, TAU);
          ctx.stroke();
        }
        ctx.restore();
      }

      if (arrive > 0) {
        const size = lerp(150, 164, morph) * (1 + 0.018 * Math.sin(T * 2.4));
        ctx.save();
        ctx.translate(ex, ey + Math.sin(T * 1.3) * 5);
        ctx.scale(arrive, arrive);
        glow(ctx, 0, 0, 430, P.cyan, 0.25 + 0.2 * power);
        glow(ctx, 0, 0, 300, P.yellow, 0.18 + 0.25 * power);
        // Orbiting mercury beads.
        for (let k = 0; k < 5; k++) {
          const a = T * 0.9 + 0.5 * Math.sin(T * 0.7 + k) + (k / 5) * TAU;
          const orbit = 236 + 14 * Math.sin(T * 1.7 + k);
          chromeBlob(ctx, chrome, Math.cos(a) * orbit, Math.sin(a) * orbit * 0.42 + 20, 9 + 3 * Math.sin(T * 2 + k), T * 3 + k, {
            variant: k % 2 ? 'holo' : 'chrome', glowColor: P.cyan, glowAlpha: 0.4, alpha: morph,
          });
        }
        // Body: liquid chrome rim around a deep enamel field.
        traceEmblem(ctx, morph, size);
        ctx.fillStyle = chrome.pattern(ctx, 'chrome', 2.6, 0, 0);
        ctx.fill();
        const shade = ctx.createLinearGradient(-size, -size, size * 0.4, size);
        shade.addColorStop(0, 'rgba(255,255,255,0.45)');
        shade.addColorStop(0.45, 'rgba(255,255,255,0)');
        shade.addColorStop(1, 'rgba(6,4,24,0.6)');
        ctx.fillStyle = shade;
        ctx.fill();
        ctx.strokeStyle = chrome.pattern(ctx, 'holo', 1.6, 0, 0);
        ctx.lineWidth = 5;
        ctx.lineJoin = 'round';
        ctx.stroke();
        traceEmblem(ctx, morph, size, 0.84);
        const field = ctx.createLinearGradient(0, -size, 0, size);
        field.addColorStop(0, '#241A7A');
        field.addColorStop(1, '#05040E');
        ctx.fillStyle = field;
        ctx.fill();
        ctx.strokeStyle = rgba(P.yellow, 0.75);
        ctx.lineWidth = 2;
        ctx.stroke();

        // Cover art cross-fades into the shield device.
        if (morph < 1) {
          ctx.save();
          ctx.globalAlpha = 1 - morph;
          chromeText(ctx, chrome, 'NFPA', 0, -46, { size: 42, glowColor: P.cyan, glowAlpha: 0.5 });
          chromeText(ctx, chrome, '70', 0, 52, { size: 92, variant: 'gold', glowColor: P.yellow });
          label(ctx, 'NATIONAL', 0, 88, { family: FONT.mono, weight: 700, size: 14, align: 'center', color: P.silver, spacing: 3 });
          label(ctx, 'ELECTRICAL CODE', 0, 108, { family: FONT.mono, weight: 700, size: 14, align: 'center', color: P.silver, spacing: 3 });
          ctx.restore();
        }
        if (morph > 0) {
          ctx.save();
          ctx.globalAlpha = morph;
          const beat = 1 + 0.05 * Math.sin(T * 5);
          glow(ctx, 0, -24, 150, P.yellow, 0.5);
          boltPath(ctx, 0, -28, 84 * beat);
          ctx.fillStyle = chrome.pattern(ctx, 'gold', 1.6, 0, 0);
          ctx.fill();
          ctx.strokeStyle = 'rgba(255,255,255,0.8)';
          ctx.lineWidth = 2;
          ctx.stroke();
          chromeText(ctx, chrome, 'NEC', 0, 118, { size: 46, glowColor: P.cyan, glowAlpha: 0.6, spacing: 4 });
          ctx.restore();
        }
        ctx.restore();
      }

      kinetic(ctx, chrome, "DON'T JUST INSTALL.", 960, 668, t - c.dont, { size: 72, glowColor: P.magenta, spacing: 4 });
      kinetic(ctx, chrome, 'MASTER THE CODE.', 960, 818, t - c.master, {
        size: 128, glowColor: P.cyan, glowAlpha: 0.8, spacing: 2, stagger: 0.045, dur: 0.6,
      });
      const sign = 'NFPA 70 · NATIONAL ELECTRICAL CODE';
      label(ctx, typed(sign, tween(t, c.master + 0.55, 0.7, easeOutCubic)), 960, 888, {
        family: FONT.mono, weight: 700, size: 21, align: 'center', color: P.yellow, spacing: 6,
      });
    }
  },
};
