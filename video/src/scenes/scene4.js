// Scene 4 — Why Knowing the Code is a Superpower.
// Push into a glowing one-line diagram. Three worked callouts lock in with
// green checks, then conductor ampacity and overcurrent protection balance.
//
// The worked example is a 30 A feeder in 3/4" EMT, six #10 THHN copper:
//   Table 310.16, 90°C column, #10 Cu ............ 40 A
//   310.15(C)(1), 4-6 current-carrying conductors . x 0.80 = 32 A
//   Table 250.122, 30 A OCPD ..................... #10 Cu EGC
//   Ch. 9 Tables 1/4/5: 6 x 0.0211 = 0.127 in² ... <= 0.213 in² (40% of 3/4" EMT)

import { H, P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeInCubic,
} from '../easing.js';
import {
  TAU, rgba, glow, neon, neonDraw, tube, kinetic, label, chip, glass, groundSymbol,
  verdict, leader, pointAt, withCamera, typed, chromeBlob,
} from '../gfx.js';
import { gratings, sunburst } from '../cosmos.js';

const SHEET = { x: 250, y: 190, w: 1420, h: 660 };
const SCREEN_Y = 500;
const WORLD = { x: 960, y: 520 };

const FEEDER = [[540, 520], [1380, 520]];
const GROUND_BUS = [[470, 620], [470, 690], [1450, 690], [1450, 620]];

const rectPts = (x, y, w, h) => [[x, y], [x + w, y], [x + w, y + h], [x, y + h], [x, y]];

function drawBlueprint(ctx, s, build) {
  const { t, T, chrome, c } = s;
  // Sheet.
  ctx.save();
  ctx.fillStyle = 'rgba(4,12,34,0.72)';
  ctx.fillRect(SHEET.x, SHEET.y, SHEET.w, SHEET.h);
  gratings(ctx, T, { alpha: 0.07, color: P.cyan, gap: 12, x0: SHEET.x, y0: SHEET.y, x1: SHEET.x + SHEET.w, y1: SHEET.y + SHEET.h });
  // Grid rules sweep out from the centre.
  const grid = easeInOutCubic(clamp(build / 1.2));
  ctx.beginPath();
  ctx.rect(SHEET.x, SHEET.y, SHEET.w, SHEET.h);
  ctx.clip();
  for (const major of [false, true]) {
    ctx.beginPath();
    const step = major ? 200 : 40;
    for (let x = SHEET.x + 10; x <= SHEET.x + SHEET.w; x += step) {
      const half = (SHEET.h / 2) * grid;
      ctx.moveTo(x, WORLD.y - half);
      ctx.lineTo(x, WORLD.y + half);
    }
    for (let y = SHEET.y + 10; y <= SHEET.y + SHEET.h; y += step) {
      const half = (SHEET.w / 2) * grid;
      ctx.moveTo(WORLD.x - half, y);
      ctx.lineTo(WORLD.x + half, y);
    }
    ctx.strokeStyle = rgba(P.cyan, major ? 0.26 : 0.1);
    ctx.lineWidth = major ? 1.6 : 1;
    ctx.stroke();
  }
  ctx.restore();
  neonDraw(ctx, rectPts(SHEET.x, SHEET.y, SHEET.w, SHEET.h), grid, P.cyan, 2.4, { alpha: 0.8, coreAlpha: 0.3 });

  // Title block.
  const tb = tween(build, 0.8, 0.5, easeOutCubic);
  label(ctx, 'FEEDER F-2 · ONE-LINE', 694, SHEET.y + SHEET.h - 44, {
    family: FONT.mono, weight: 700, size: 15, color: P.cyan, alpha: tb, spacing: 2,
  });
  label(ctx, 'SHEET E-201', 694, SHEET.y + SHEET.h - 22, {
    family: FONT.mono, weight: 500, size: 13, color: P.steel, alpha: tb, spacing: 2,
  });

  // Equipment.
  const d = (start, dur = 0.6) => easeInOutCubic(prog(build, start, dur));
  const boxes = [
    { x: 400, name: 'MDP', sub: '120/240 V' },
    { x: 1380, name: 'SUB · EVSE', sub: '24 A CONT.' },
  ];
  boxes.forEach((b, i) => {
    const p = d(0.5 + i * 0.25);
    if (p <= 0) return;
    ctx.fillStyle = rgba('#06163A', 0.85 * p);
    ctx.fillRect(b.x, 420, 140, 200);
    neonDraw(ctx, rectPts(b.x, 420, 140, 200), p, P.cyan, 3);
    label(ctx, b.name, b.x + 70, 404, { family: FONT.mono, weight: 800, size: 19, align: 'center', color: P.white, alpha: p, spacing: 2 });
    label(ctx, b.sub, b.x + 70, 646, { family: FONT.mono, weight: 500, size: 14, align: 'center', color: P.steel, alpha: p, spacing: 1 });
    // Bus bars.
    for (let k = 0; k < 3; k++) {
      neonDraw(ctx, [[b.x + 38 + k * 32, 446], [b.x + 38 + k * 32, 596]], p, P.silver, 3, { alpha: 0.5, coreAlpha: 0 });
    }
  });
  // Breaker in the main panel.
  const bk = d(0.9, 0.5);
  if (bk > 0) {
    neonDraw(ctx, rectPts(486, 498, 44, 44), bk, P.yellow, 2.6);
    label(ctx, '30 A', 508, 527, { family: FONT.mono, weight: 800, size: 15, align: 'center', color: P.yellow, alpha: bk });
    label(ctx, '2-POLE', 508, 564, { family: FONT.mono, weight: 700, size: 11, align: 'center', color: P.yellow, alpha: bk, spacing: 1 });
  }

  // Feeder raceway with conductors.
  const fd = d(1.0, 0.9);
  if (fd > 0) {
    const run = [[FEEDER[0][0], 520], [lerp(FEEDER[0][0], FEEDER[1][0], fd), 520]];
    tube(ctx, chrome, run, 30, { variant: 'dark', glowColor: P.cyan, cap: 'butt' });
    for (const [dy, color] of [[-8, P.copper], [0, P.red], [8, P.white]]) {
      neon(ctx, run.map(([x, y]) => [x, y + dy]), color, 2.4, { halo: 0.5, coreAlpha: 0.2 });
    }
    label(ctx, '¾" EMT · 6 × #10 THHN Cu', 960, 482, {
      family: FONT.mono, weight: 800, size: 20, align: 'center', color: P.white, alpha: tween(build, 1.6, 0.4, easeOutCubic), spacing: 1.5,
    });
    // Current on the move.
    if (fd >= 1) {
      for (let k = 0; k < 4; k++) {
        const u = easeInOutCubic((T * 0.5 + k / 4) % 1);
        const [px, py] = pointAt(FEEDER, u);
        glow(ctx, px, py, 40, P.cyan, 0.7);
      }
    }
  }

  // Equipment grounding conductor and earth reference.
  const gd = tween(t, c.bond + 0.1, 0.9, easeInOutCubic);
  neonDraw(ctx, GROUND_BUS, gd, P.green, 3.4);
  if (gd > 0.5) groundSymbol(ctx, 960, 690, 56, P.green, prog(gd, 0.5, 0.5), 3.4);
  label(ctx, 'EGC · #10 Cu', 810, 716, {
    family: FONT.mono, weight: 800, size: 17, align: 'center', color: P.green, alpha: tween(gd, 0.6, 0.4, easeOutCubic), spacing: 1.5,
  });
  if (gd >= 1) {
    const u = easeInOutCubic((T * 0.45) % 1);
    const [px, py] = pointAt(GROUND_BUS, u);
    glow(ctx, px, py, 34, P.green, 0.9);
  }

  // Feeder load calculation pinned to the run.
  const lc = easeOutBack(prog(t, c.feeder, 0.5));
  if (lc > 0) {
    chip(ctx, chrome, 'LOAD: 24 A CONT. × 1.25 = 30 A · 215.2', 960, 574, {
      size: 18, color: P.yellow, align: 'center', border: 'gold', scale: lc,
    });
  }
}

function callout(ctx, s, box, age, accent, header, subhead, body) {
  if (age <= 0) return;
  const e = easeOutBack(prog(age, 0, 0.5));
  ctx.save();
  ctx.translate(box.x + box.w / 2, box.y + box.h / 2);
  ctx.scale(0.6 + 0.4 * e, 0.6 + 0.4 * e);
  ctx.translate(-box.w / 2, -box.h / 2);
  ctx.globalAlpha = clamp(e);
  glass(ctx, s.chrome, 0, 0, box.w, box.h, { r: 18, border: accent, borderWidth: 2.2, fill: 'rgba(5,6,22,0.88)', glowColor: P.cyan, glowAlpha: 0.12 });
  label(ctx, header, 26, 46, { family: FONT.mono, weight: 800, size: 31, color: P.yellow, spacing: 1.5, glowColor: P.yellow, glowBlur: 10 });
  label(ctx, subhead, 26, 72, { family: FONT.mono, weight: 700, size: 15, color: P.cyan, spacing: 2.5 });
  body(age);
  ctx.restore();
}

export default {
  id: 'superpower',
  name: 'THE CODE IS A SUPERPOWER',
  transcript:
    'Knowing the code book is a straight-up superpower. When you understand the physics behind the rules—' +
    'starting your THHN ampacity derating from the 90-degree column in Table 310.16, mastering Article 250 bonding, ' +
    "and nailing feeder load calculations—you don't guess. You engineer.",
  storyboardSeconds: 20,
  cues: {
    power: 'straight-up superpower',
    understand: 'When you understand',
    derate: 'starting your THHN',
    column: 'from the 90-degree column',
    table: 'in Table 310.16',
    bond: 'mastering Article 250',
    feeder: 'nailing feeder load',
    guess: "you don't guess",
    engineer: 'You engineer',
  },
  hud(c) {
    return {
      years: [],
      codes: [
        [0.2, 'NFPA 70', 'KNOW THE BOOK · OWN THE JOB'],
        [c.derate, 'TABLE 310.16', 'THHN: START DERATING AT 90°C'],
        [c.bond, 'ARTICLE 250', 'GROUNDING + BONDING'],
        [c.feeder, 'ARTICLE 220', 'FEEDER + SERVICE LOAD CALCS'],
        [c.guess, 'ARTICLE 240', 'OVERCURRENT PROTECTION'],
      ],
    };
  },

  draw(ctx, s) {
    const { t, T, chrome, cosmos, c } = s;
    cosmos.draw(ctx, T, 'tide');

    const push = tween(t, c.understand - 0.35, 1.6, easeInOutCubic);
    const zoom = lerp(0.6, 1, push);
    const cam = { x: WORLD.x, y: WORLD.y, zoom, screenY: SCREEN_Y };
    const project = ([wx, wy]) => [960 + (wx - cam.x) * zoom, SCREEN_Y + (wy - cam.y) * zoom];

    const introOut = 1 - tween(t, c.understand - 0.4, 0.5, easeInCubic);
    sunburst(ctx, 960, 480, T, { alpha: 0.16 * introOut, color: P.violet, accent: P.cyan, wedges: 36, twist: 1.4 });

    ctx.save();
    ctx.globalAlpha = lerp(0.45, 1, push);
    withCamera(ctx, cam, () => drawBlueprint(ctx, s, t - (c.understand - 0.9)));
    ctx.restore();

    // ---- intro statement
    if (introOut > 0) {
      ctx.save();
      ctx.translate(960, 470);
      ctx.scale(1 + (1 - introOut) * 0.9, 1 + (1 - introOut) * 0.9);
      ctx.translate(-960, -470);
      ctx.globalAlpha = introOut;
      kinetic(ctx, chrome, 'KNOWING THE CODE IS A', 960, 380, t - 0.3, { size: 62, glowColor: P.cyan, spacing: 3 });
      kinetic(ctx, chrome, 'SUPERPOWER', 960, 540, t - c.power, { size: 150, variant: 'holo', glowColor: P.magenta, spacing: 2 });
      ctx.restore();
    }

    // ---- callout 1: Table 310.16
    const C1 = { x: 56, y: 118, w: 610, h: 290 };
    const a1 = t - c.derate;
    if (a1 > 0) leader(ctx, [C1.x + C1.w - 70, C1.y + C1.h], project([760, 505]), tween(a1, 0.3, 0.5), P.cyan);
    callout(ctx, s, C1, a1, 'cyan', 'TABLE 310.16', '90°C COLUMN DERATING', () => {
      const cols = [26, 200, 330, 460];
      const heads = ['AWG · Cu', '60°C', '75°C', '90°C'];
      const rows = [['#12', '20', '25', '30'], ['#10', '30', '35', '40'], ['#8', '40', '50', '55']];
      const colLit = tween(t, c.column, 0.55, easeInOutCubic);
      const rowLit = tween(t, c.column + 0.35, 0.45, easeInOutCubic);
      // 90°C column and the #10 row sweep into focus, crossing on 40 A.
      ctx.fillStyle = rgba(P.cyan, 0.2);
      ctx.fillRect(cols[3] - 16, 90, 110, 124 * colLit);
      ctx.fillStyle = rgba(P.yellow, 0.16);
      ctx.fillRect(18, 152, (C1.w - 36) * rowLit, 30);
      heads.forEach((h, i) => label(ctx, h, cols[i], 110, {
        family: FONT.mono, weight: 700, size: 15, color: i === 3 && colLit > 0.5 ? P.cyan : P.steel, spacing: 1,
      }));
      rows.forEach((row, r) => row.forEach((cell, i) => {
        const hot = r === 1 && i === 3 && rowLit > 0.8;
        label(ctx, cell, cols[i], 144 + r * 30, {
          family: FONT.mono, weight: hot ? 800 : 700, size: hot ? 24 : 20,
          color: hot ? P.yellow : r === 1 || i === 3 ? P.white : P.steel, glowColor: hot ? P.yellow : null,
        });
      }));
      if (rowLit > 0.8) {
        const k = easeOutBack(prog(rowLit, 0.8, 0.2));
        ctx.strokeStyle = rgba(P.yellow, 0.95);
        ctx.lineWidth = 2.5;
        ctx.strokeRect(cols[3] - 12, 167 - 15 * k, 74, 30 * k);
      }
      const math = '40 A × 0.80 = 32 A';
      label(ctx, typed(math, tween(t, c.table + 0.1, 0.7, easeOutCubic)), 26, 250, {
        family: FONT.mono, weight: 800, size: 30, color: P.white, spacing: 1, glowColor: P.cyan, glowBlur: 10,
      });
      label(ctx, '4–6 CCC · 310.15(C)(1)', 26, 274, {
        family: FONT.mono, weight: 500, size: 14, color: P.silver, alpha: tween(t, c.table + 0.6, 0.4, easeOutCubic), spacing: 1.5,
      });
      verdict(ctx, C1.w - 60, 238, 62, t - (c.table + 0.9), true);
    });

    // ---- callout 2: Article 250
    const C2 = { x: 1286, y: 118, w: 578, h: 240 };
    const a2 = t - c.bond;
    if (a2 > 0) leader(ctx, [C2.x + C2.w - 150, C2.y + C2.h], project([1450, 656]), tween(a2, 0.3, 0.5), P.green);
    callout(ctx, s, C2, a2, 'green', 'ARTICLE 250', 'GROUNDING & BONDING', (age) => {
      groundSymbol(ctx, 68, 92, 64, P.green, prog(age, 0.3, 0.6), 4);
      label(ctx, 'EGC · TABLE 250.122', 136, 128, { family: FONT.mono, weight: 800, size: 23, color: P.green, glowColor: P.green, glowBlur: 8 });
      label(ctx, typed('30 A OCPD → #10 Cu', tween(age, 0.5, 0.6, easeOutCubic)), 136, 164, {
        family: FONT.mono, weight: 800, size: 23, color: P.white,
      });
      label(ctx, '250.4(A)(5) · EFFECTIVE FAULT-CURRENT PATH', 26, 212, {
        family: FONT.mono, weight: 500, size: 14, color: P.silver, alpha: tween(age, 0.8, 0.4, easeOutCubic), spacing: 1,
      });
      verdict(ctx, C2.w - 60, 138, 62, age - 1.1, true);
    });

    // ---- callout 3: Chapter 9 conduit fill
    const C3 = { x: 56, y: 642, w: 610, h: 250 };
    const a3 = t - (c.feeder + 0.3);
    if (a3 > 0) leader(ctx, [C3.x + C3.w - 40, C3.y], project([640, 536]), tween(a3, 0.3, 0.5), P.cyan);
    callout(ctx, s, C3, a3, 'cyan', 'CHAPTER 9', 'CONDUIT FILL · TABLES 1, 4 + 5', (age) => {
      // Raceway cross-section filling with conductors.
      const cx = 92;
      const cy = 160;
      ctx.beginPath();
      ctx.arc(cx, cy, 58, 0, TAU);
      ctx.fillStyle = 'rgba(2,4,14,0.95)';
      ctx.fill();
      ctx.strokeStyle = chrome.pattern(ctx, 'chrome', 1.4, 0, 0);
      ctx.lineWidth = 8;
      ctx.stroke();
      for (let i = 0; i < 6; i++) {
        const k = easeOutBack(prog(age, 0.3 + i * 0.09, 0.35));
        if (k <= 0) continue;
        const a = (i / 6) * TAU + 0.4;
        const r = i === 0 ? 0 : 27;
        const wx = cx + (i === 0 ? 0 : Math.cos(a) * r);
        const wy = cy + (i === 0 ? 0 : Math.sin(a) * r);
        ctx.fillStyle = [P.copper, P.red, P.white, P.copper, P.red, P.green][i];
        ctx.beginPath();
        ctx.arc(wx, wy, 11.5 * k, 0, TAU);
        ctx.fill();
      }
      label(ctx, typed('6 × 0.0211 = 0.127 in²', tween(age, 0.5, 0.6, easeOutCubic)), 178, 128, {
        family: FONT.mono, weight: 800, size: 24, color: P.white, glowColor: P.cyan, glowBlur: 8,
      });
      label(ctx, '≤ 0.213 in²  (40% · ¾" EMT)', 178, 162, {
        family: FONT.mono, weight: 700, size: 19, color: P.cyan, alpha: tween(age, 0.7, 0.35, easeOutCubic),
      });
      // Fill gauge against the 40% limit.
      const gx = 178;
      const gw = 300;
      const fill = tween(age, 0.6, 0.6, easeInOutCubic) * 0.238;
      ctx.fillStyle = 'rgba(124,132,166,0.25)';
      ctx.fillRect(gx, 184, gw, 12);
      ctx.fillStyle = P.green;
      ctx.fillRect(gx, 184, gw * (fill / 0.6), 12);
      ctx.fillStyle = P.yellow;
      ctx.fillRect(gx + gw * (0.4 / 0.6) - 1.5, 178, 3, 24);
      label(ctx, `${(fill * 100).toFixed(1)}% FILL`, gx, 224, { family: FONT.mono, weight: 800, size: 15, color: P.green, spacing: 1.5 });
      label(ctx, '40% MAX', gx + gw * (0.4 / 0.6), 224, { family: FONT.mono, weight: 700, size: 14, color: P.yellow, align: 'center', spacing: 1 });
      verdict(ctx, C3.w - 60, 150, 62, age - 1.1, true);
    });

    // ---- balance: conductor ampacity against overcurrent protection
    const sa = t - (c.guess - 0.9);
    if (sa > 0) {
      const rise = easeOutBack(prog(sa, 0, 0.6));
      const settle = easeOutBack(prog(sa, 0.35, 0.95));
      const tilt = 0.16 * (1 - settle);
      const px = 1290;
      const py = 776;
      const arm = 250;
      ctx.save();
      ctx.translate(px, py);
      ctx.scale(rise, rise);
      glow(ctx, 0, 40, 330, P.green, 0.16 * clamp(settle));
      tube(ctx, chrome, [[0, 0], [0, 138]], 16, { variant: 'chrome' });
      tube(ctx, chrome, [[-78, 142], [78, 142]], 18, { variant: 'chrome' });
      const lx = -Math.cos(tilt) * arm;
      const ly = -Math.sin(tilt) * arm;
      tube(ctx, chrome, [[lx, ly], [-lx, -ly]], 13, { variant: 'holo', glowColor: P.violet });
      chromeBlob(ctx, chrome, 0, 0, 20, T * 2, { variant: 'gold', glowColor: P.yellow, wobble: 0.06 });
      const pans = [
        [lx, ly, '#10 THHN Cu', '32 A', P.copper],
        [-lx, -ly, '30 A OCPD', 'ART. 240', P.yellow],
      ];
      for (const [ex, ey, top, bottom, color] of pans) {
        neon(ctx, [[ex, ey], [ex - 62, ey + 68]], P.silver, 1.6, { coreAlpha: 0 });
        neon(ctx, [[ex, ey], [ex + 62, ey + 68]], P.silver, 1.6, { coreAlpha: 0 });
        tube(ctx, chrome, [[ex - 76, ey + 70], [ex + 76, ey + 70]], 10, { variant: 'chrome' });
        label(ctx, top, ex, ey + 104, { family: FONT.mono, weight: 800, size: 17, align: 'center', color, spacing: 1 });
        label(ctx, bottom, ex, ey + 136, { family: FONT.mono, weight: 800, size: 27, align: 'center', color: P.white, spacing: 1, glowColor: color });
      }
      ctx.restore();
      verdict(ctx, px, py - 62, 60, sa - 1.15, true);
      const ok = easeOutBack(prog(sa, 1.3, 0.4));
      if (ok > 0) chip(ctx, chrome, '32 A ≥ 30 A · 240.4(D)', px, py + 78, { size: 19, color: P.green, align: 'center', border: 'green', scale: ok });
    }

    // ---- the line that lands the scene
    const guessT = t - c.guess;
    const engT = t - c.engineer;
    if (guessT > 0 && engT <= 0.1) {
      ctx.save();
      ctx.globalAlpha = 1 - tween(t, c.engineer - 0.2, 0.3, easeInCubic);
      kinetic(ctx, chrome, "YOU DON'T GUESS.", 976, 250, guessT, { size: 46, glowColor: P.red, variant: 'red', spacing: 3 });
      ctx.restore();
    }
    if (engT > 0) {
      const veil = tween(engT, 0, 0.5, easeOutCubic);
      ctx.fillStyle = `rgba(3,2,12,${0.62 * veil})`;
      ctx.fillRect(0, 0, 1920, H);
      sunburst(ctx, 960, 480, T, { alpha: 0.2 * veil, color: P.cyan, accent: P.green, wedges: 36, twist: 1.2 });
      const hit = prog(engT, 0, 0.9);
      if (hit < 1) {
        ctx.save();
        ctx.globalCompositeOperation = 'lighter';
        ctx.strokeStyle = rgba(P.cyan, 0.8 * (1 - hit));
        ctx.lineWidth = 5;
        ctx.beginPath();
        ctx.arc(960, 480, 120 + easeOutCubic(hit) * 900, 0, TAU);
        ctx.stroke();
        ctx.restore();
      }
      kinetic(ctx, chrome, 'YOU ENGINEER.', 960, 530, engT, { size: 150, glowColor: P.cyan, spacing: 2, stagger: 0.03 });
    }
  },
};
