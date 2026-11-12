// Scene 3 — The "Straight Installer" Trap.
// Split screen. Both sides can pull wire and bend pipe; only one knows why.
// The blind side collects a red tag, three violations and a $4,500 rework bill.

import { W, P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeInCubic,
} from '../easing.js';
import {
  TAU, rgba, hash, glow, neon, tube, chromeText, kinetic, label, chip, glass, roundRect,
  partial, pointAt, groundSymbol, verdict, leader, money, spark, quadPoints,
} from '../gfx.js';
import { warpGrid, gratings } from '../cosmos.js';

const LP = { x: 70, y: 150, w: 860, h: 800 };
const RP = { x: 990, y: 150, w: 860, h: 800 };

// Polyline with its corners swept round, the way a bender leaves them.
function swept(pts, r) {
  const out = [pts[0]];
  for (let i = 1; i < pts.length - 1; i++) {
    const [px, py] = pts[i - 1];
    const [cx, cy] = pts[i];
    const [nx, ny] = pts[i + 1];
    const d0 = Math.hypot(cx - px, cy - py);
    const d1 = Math.hypot(nx - cx, ny - cy);
    const a = [cx + ((px - cx) / d0) * r, cy + ((py - cy) / d0) * r];
    const b = [cx + ((nx - cx) / d1) * r, cy + ((ny - cy) / d1) * r];
    out.push(...quadPoints(a[0], a[1], cx, cy, b[0], b[1], 10));
  }
  out.push(pts[pts.length - 1]);
  return out;
}

const CONDUIT = swept([[60, 590], [300, 590], [300, 400], [520, 400], [520, 290], [690, 290]], 52);
const WIRES = [
  { variant: 'copper', end: [800, 222] },
  { variant: 'red', end: [812, 268] },
  { variant: 'chrome', end: [812, 314] },
  { variant: 'green', end: [800, 360] },
];

const CARDS = [
  {
    cue: 'box',
    bad: { title: 'BOX FILL · 314.16', calc: '11 × 2.25 = 24.75 in³  >  21.0 in³', note: '4" SQ × 1½" BOX · #12 AWG · OVERSTUFFED' },
    good: { title: 'BOX FILL · 314.16', calc: '8 × 2.25 = 18.0 in³  ≤  21.0 in³', note: '4" SQ × 1½" BOX · #12 AWG · ROOM TO SPARE' },
    icon: iconBoxFill,
  },
  {
    cue: 'ground',
    bad: { title: 'GROUNDING · 250.148', calc: 'EGC NOT BONDED TO METAL BOX', note: 'FAULT CURRENT HAS NO PATH HOME' },
    good: { title: 'GROUNDING · 250.148', calc: 'EGC BONDED · SIZED PER T250.122', note: 'LOW-IMPEDANCE FAULT PATH' },
    icon: iconGround,
  },
  {
    cue: 'derate',
    bad: { title: 'DERATING · 310.15(C)(1)', calc: '10 CCC · 30 A × 0.50 = 15 A', note: '#12 THHN · 15 A < 20 A BREAKER · IT COOKS' },
    good: { title: 'DERATING · 310.15(C)(1)', calc: '6 CCC · 30 A × 0.80 = 24 A', note: '#12 THHN · 24 A ≥ 20 A BREAKER · RUNS COOL' },
    icon: iconDerate,
  },
];

const BILL = [
  { cue: 'drywall', text: 'DRYWALL', cost: 1200 },
  { cue: 'labor', text: 'LABOR HOURS', cost: 2400 },
  { cue: 'profit', text: 'LOST PROFIT', cost: 900 },
];

// ------------------------------------------------------------------- icons

function iconBoxFill(ctx, bad, T) {
  const color = bad ? P.red : P.cyan;
  neon(ctx, [[-44, -44], [44, -44], [44, 44], [-44, 44], [-44, -44]], P.silver, 3);
  const n = bad ? 11 : 8;
  for (let i = 0; i < n; i++) {
    let x;
    let y;
    if (bad) {
      // Jammed in, some forced out past the lip.
      x = -34 + hash(i * 3.3) * 68 + Math.sin(T * 9 + i) * 1.5;
      y = -62 + hash(i * 7.7 + 2) * 96;
    } else {
      x = -30 + (i % 4) * 20;
      y = -12 + Math.floor(i / 4) * 24;
    }
    ctx.fillStyle = rgba(bad ? (i % 2 ? P.copper : P.red) : P.cyan, 0.9);
    ctx.beginPath();
    ctx.arc(x, y, 8.5, 0, TAU);
    ctx.fill();
    ctx.strokeStyle = 'rgba(4,3,12,0.9)';
    ctx.lineWidth = 2;
    ctx.stroke();
  }
  glow(ctx, 0, 0, 80, color, bad ? 0.3 + 0.15 * Math.sin(T * 8) : 0.2);
}

function iconGround(ctx, bad, T) {
  neon(ctx, [[-38, -52], [38, -52], [38, -6], [-38, -6], [-38, -52]], P.silver, 3);
  ctx.fillStyle = rgba(P.silver, 0.8);
  ctx.beginPath();
  ctx.arc(0, -29, 6, 0, TAU);
  ctx.fill();
  if (bad) {
    neon(ctx, [[0, -6], [0, 6]], P.red, 3);
    neon(ctx, [[0, 20], [0, 26]], P.red, 3);
    spark(ctx, 0, 13, (T * 1.7) % 0.6, Math.floor(T * 1.7 / 0.6) + 5, P.yellow, 0.45);
    groundSymbol(ctx, 0, 22, 34, rgba(P.steel, 1), 1, 3);
  } else {
    neon(ctx, [[0, -6], [0, 26]], P.green, 3);
    groundSymbol(ctx, 0, 22, 34, P.green, 1, 3);
    const u = easeInOutCubic((T * 0.9) % 1);
    glow(ctx, 0, lerp(-29, 44, u), 18, P.green, 0.9);
  }
}

function iconDerate(ctx, bad, T) {
  const color = bad ? P.red : P.cyan;
  if (bad) {
    for (let k = 0; k < 3; k++) {
      const rp = (T * 0.8 + k / 3) % 1;
      ctx.strokeStyle = rgba(P.copper, 0.6 * (1 - rp));
      ctx.lineWidth = 2.5;
      ctx.beginPath();
      ctx.arc(0, 0, 44 + easeOutCubic(rp) * 26, 0, TAU);
      ctx.stroke();
    }
    glow(ctx, 0, 0, 90, P.red, 0.45 + 0.2 * Math.sin(T * 7));
  }
  ctx.beginPath();
  ctx.arc(0, 0, 44, 0, TAU);
  ctx.fillStyle = 'rgba(4,3,12,0.9)';
  ctx.fill();
  ctx.strokeStyle = rgba(P.silver, 0.95);
  ctx.lineWidth = 5;
  ctx.stroke();
  const spots = bad
    ? [[0, 0], [-19, -4], [19, 4], [-8, -22], [10, -20], [-10, 21], [9, 23], [-27, 15], [28, -14], [-26, -22]]
    : [[0, -18], [16, -9], [16, 9], [0, 18], [-16, 9], [-16, -9]];
  spots.forEach(([x, y], i) => {
    const heat = bad ? 0.7 + 0.3 * Math.sin(T * 10 + i) : 1;
    ctx.fillStyle = bad ? rgba(i % 3 ? P.red : P.yellow, heat) : rgba(color, 0.92);
    ctx.beginPath();
    ctx.arc(x, y, 8, 0, TAU);
    ctx.fill();
  });
}

// ------------------------------------------------------------------ pieces

function drawRun(ctx, s, panel, isLeft) {
  const { t, T, chrome, c } = s;
  const bend = tween(t, c.anyone - 0.15, 1.15, easeInOutCubic);
  if (bend <= 0) return;
  ctx.save();
  ctx.translate(panel.x, panel.y + 20);

  // The blind side photocopies the last job: stale echoes of the same run.
  if (isLeft) {
    const echo = tween(t, c.copies, 0.7, easeOutCubic);
    for (let k = 3; k >= 1; k--) {
      if (echo <= 0) break;
      ctx.save();
      ctx.translate(k * 26 * echo, -k * 22 * echo);
      neon(ctx, CONDUIT, P.red, 3, { alpha: (0.5 / k) * echo, coreAlpha: 0 });
      ctx.restore();
    }
  }

  tube(ctx, chrome, partial(CONDUIT, bend), 30, { variant: 'chrome' });
  // Couplings.
  for (const u of [0.02, 0.36, 0.7, 0.985]) {
    if (bend < u) continue;
    const [x, y] = pointAt(CONDUIT, u);
    ctx.fillStyle = chrome.pattern(ctx, 'dark', 1, 0, 0);
    ctx.fillRect(x - 9, y - 19, 18, 38);
    ctx.strokeStyle = 'rgba(255,255,255,0.5)';
    ctx.lineWidth = 1.2;
    ctx.strokeRect(x - 9, y - 19, 18, 38);
  }
  // Conductors fishing out of the far end.
  WIRES.forEach((w, i) => {
    const pull = tween(t, c.anyone + 0.55 + i * 0.1, 0.9, easeInOutCubic);
    if (pull <= 0) return;
    const pts = quadPoints(690, 290, 760, 290, w.end[0], w.end[1], 14);
    tube(ctx, chrome, partial(pts, pull), 8, { variant: w.variant });
  });

  const tagPull = easeOutBack(prog(t, c.anyone + 0.25, 0.4));
  const tagBend = easeOutBack(prog(t, c.bend, 0.4));
  if (tagPull > 0) chip(ctx, chrome, 'PULL WIRE', 700, 170, { size: 19, color: P.white, align: 'center', scale: tagPull });
  if (tagBend > 0) chip(ctx, chrome, 'BEND PIPE', 180, 676, { size: 19, color: P.white, align: 'center', scale: tagBend });

  if (isLeft) {
    const stamp = easeOutBack(prog(t, c.copies + 0.2, 0.45));
    if (stamp > 0) {
      ctx.save();
      ctx.translate(560, 560);
      ctx.rotate(-0.09);
      chip(ctx, chrome, 'COPY OF THE LAST JOB', 0, 0, { size: 22, color: P.red, align: 'center', border: 'red', scale: stamp });
      ctx.restore();
    }
    // Blindfold.
    const blind = tween(t, c.blind, 0.55, easeInOutCubic);
    if (blind > 0) {
      ctx.save();
      ctx.beginPath();
      ctx.rect(0, 0, panel.w, panel.h);
      ctx.clip();
      const bw = panel.w * blind;
      const g = ctx.createLinearGradient(0, 300, 0, 470);
      g.addColorStop(0, 'rgba(2,1,6,0.0)');
      g.addColorStop(0.18, 'rgba(2,1,6,0.96)');
      g.addColorStop(0.82, 'rgba(2,1,6,0.96)');
      g.addColorStop(1, 'rgba(2,1,6,0.0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 300, bw, 170);
      ctx.restore();
      kinetic(ctx, chrome, 'WALKING BLIND', panel.w / 2, 406, t - (c.blind + 0.2), {
        size: 60, variant: 'red', glowColor: P.red, spacing: 3,
      });
    }
  } else {
    // The pro sees the rule behind every move.
    const notes = [
      [[300, 500], [150, 330], '358.26 · ≤ 360° OF BENDS'],
      [[410, 400], [390, 220], 'CHAPTER 9 · 40% FILL'],
      [[800, 360], [640, 480], '250.118 · EGC PATH'],
    ];
    notes.forEach(([to, from, text], i) => {
      const p = tween(t, c.copies + i * 0.28, 0.55, easeInOutCubic);
      if (p <= 0) return;
      leader(ctx, from, to, p, P.cyan);
      chip(ctx, chrome, text, from[0], from[1] - 22, {
        size: 18, color: P.cyan, align: 'center', border: 'cyan', alpha: p, scale: 0.85 + 0.15 * easeOutBack(p),
      });
    });
    const why = easeOutBack(prog(t, c.blind + 0.15, 0.5));
    if (why > 0) {
      chromeText(ctx, chrome, 'KNOWS THE WHY', panel.w / 2, 700, {
        size: 52, variant: 'cyan', glowColor: P.cyan, alpha: clamp(why), spacing: 3,
      });
    }
  }
  ctx.restore();
}

function drawCard(ctx, s, panel, i, bad, age) {
  if (age <= 0) return;
  const { T, chrome } = s;
  const card = CARDS[i];
  const data = bad ? card.bad : card.good;
  const e = easeOutBack(prog(age, 0, 0.5));
  const x = panel.x + 28 + (1 - e) * (bad ? -90 : 90);
  const y = panel.y + 104 + i * 166;
  const w = panel.w - 56;
  const h = 150;
  const accent = bad ? P.red : P.cyan;
  ctx.save();
  ctx.globalAlpha = clamp(e);
  glass(ctx, chrome, x, y, w, h, {
    r: 14, border: bad ? 'red' : 'cyan', borderWidth: 2, tint: accent,
    glowColor: accent, glowAlpha: bad ? 0.14 + 0.3 * (1 - easeOutCubic(prog(age, 0, 0.8))) : 0.08,
  });
  ctx.save();
  ctx.translate(x + 82, y + 75);
  card.icon(ctx, bad, T);
  ctx.restore();
  label(ctx, data.title, x + 172, y + 44, { family: FONT.display, weight: 700, size: 23, color: P.white, spacing: 1 });
  label(ctx, data.calc.slice(0, Math.round(data.calc.length * tween(age, 0.25, 0.6, easeOutCubic))), x + 172, y + 86, {
    family: FONT.mono, weight: 800, size: 22, color: accent, glowColor: accent, glowBlur: 8,
  });
  label(ctx, data.note, x + 172, y + 120, {
    family: FONT.mono, weight: 500, size: 15.5, color: P.silver, alpha: tween(age, 0.5, 0.4, easeOutCubic), spacing: 0.5,
  });
  verdict(ctx, x + w - 54, y + 75, 58, age - 0.55, !bad);
  ctx.restore();
}

function drawTag(ctx, s) {
  const { t, chrome, c } = s;
  const slam = prog(t, c.tag, 0.45);
  if (slam <= 0) return;
  const e = easeOutBack(slam);
  const park = tween(t, c.box - 0.35, 0.55, easeInOutCubic);
  const x = lerp(LP.x + LP.w / 2, LP.x + LP.w - 150, park);
  const y = lerp(LP.y + 400, LP.y + 48, park);
  const sc = lerp(lerp(2.4, 1.15, e), 0.37, park);
  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(lerp(-0.5, -0.14, e) * (1 - park) - 0.05 * park);
  ctx.scale(sc, sc);
  ctx.globalAlpha = clamp(slam * 3);
  glow(ctx, 0, 0, 380, P.red, 0.5);
  // Tag body with clipped corners and a tie hole.
  ctx.beginPath();
  ctx.moveTo(-250, -70);
  ctx.lineTo(-200, -120);
  ctx.lineTo(250, -120);
  ctx.lineTo(250, 120);
  ctx.lineTo(-200, 120);
  ctx.lineTo(-250, 70);
  ctx.closePath();
  ctx.moveTo(-196, 0);
  ctx.arc(-212, 0, 16, 0, TAU, true);
  ctx.fillStyle = chrome.pattern(ctx, 'red', 3.4, 0, 0);
  ctx.fill('evenodd');
  ctx.fillStyle = 'rgba(120,0,24,0.42)';
  ctx.fill('evenodd');
  ctx.strokeStyle = 'rgba(255,220,228,0.9)';
  ctx.lineWidth = 4;
  ctx.lineJoin = 'round';
  ctx.stroke();
  label(ctx, 'FAILED INSPECTION', 30, -62, {
    family: FONT.display, weight: 700, size: 30, align: 'center', color: '#FFFFFF', spacing: 3,
  });
  label(ctx, 'RED TAG', 30, 34, {
    family: FONT.display, weight: 900, size: 92, align: 'center', color: '#FFFFFF', spacing: 2, glowColor: '#FFFFFF', glowBlur: 18,
  });
  label(ctx, 'NOT APPROVED · CORRECT + RE-INSPECT', 30, 84, {
    family: FONT.mono, weight: 800, size: 17, align: 'center', color: '#FFE0E6', spacing: 1.5,
  });
  ctx.restore();
}

export default {
  id: 'installer-trap',
  name: 'THE STRAIGHT-INSTALLER TRAP',
  transcript:
    'Here is the brutal truth of the trade: anyone can pull wire and bend pipe. ' +
    'A straight installer who only copies what they saw on the last job is walking blind. ' +
    'When the inspector drops a red tag for a blown box-fill calc, a grounding violation, or botched derating, ' +
    'that installer gets hit hard—ripping out drywall, burning labor hours, and bleeding profit.',
  storyboardSeconds: 20,
  cues: {
    anyone: 'anyone can pull wire',
    bend: 'bend pipe',
    copies: 'who only copies',
    blind: 'is walking blind',
    inspector: 'When the inspector',
    tag: 'drops a red tag',
    box: 'blown box-fill',
    ground: 'a grounding violation',
    derate: 'botched derating',
    hit: 'that installer gets hit',
    drywall: 'ripping out drywall',
    labor: 'burning labor hours',
    profit: 'bleeding profit',
  },
  hud(c) {
    return {
      years: [],
      codes: [
        [0.2, 'ARTICLE 90.4', 'ENFORCEMENT · THE AHJ DECIDES'],
        [c.box, 'ARTICLE 314.16', 'BOX FILL CALCULATIONS'],
        [c.ground, 'ARTICLE 250', 'GROUNDING + BONDING'],
        [c.derate, 'TABLE 310.15(C)(1)', 'ADJUSTMENT FACTORS · CCC COUNT'],
      ],
    };
  },

  draw(ctx, s) {
    const { t, T, chrome, cosmos, c } = s;
    cosmos.draw(ctx, T, 'ember');

    // Impact shake when the tag lands.
    const hit = 1 - easeOutCubic(prog(t, c.tag + 0.12, 0.55));
    const shake = t > c.tag + 0.12 ? hit : 0;
    ctx.save();
    ctx.translate(Math.sin(t * 71) * 16 * shake, Math.cos(t * 53) * 11 * shake);

    // ---- headline: slams centre stage, then docks above the split
    const dock = tween(t, c.anyone - 0.45, 0.6, easeInOutCubic);
    const headY = lerp(500, 108, dock);
    const headSize = lerp(128, 48, dock);
    if (dock <= 0) {
      kinetic(ctx, chrome, 'THE BRUTAL TRUTH', 960, headY, t - 0.3, { size: headSize, variant: 'red', glowColor: P.red, spacing: 3 });
      label(ctx, 'OF THE TRADE', 960, 580, {
        family: FONT.display, weight: 700, size: 36, align: 'center', color: P.white, spacing: 10,
        alpha: tween(t, 1.0, 0.5, easeOutCubic),
      });
    } else {
      chromeText(ctx, chrome, 'THE BRUTAL TRUTH', 960, headY, { size: headSize, variant: 'red', glowColor: P.red, spacing: 3 });
    }

    // ---- the two panels
    const open = easeOutBack(prog(t, c.anyone - 0.4, 0.7));
    if (open > 0) {
      const slide = (1 - open) * 700;
      const redFlash =
        0.42 * (1 - easeOutCubic(prog(t, c.tag + 0.12, 0.9))) * (t > c.tag + 0.12 ? 1 : 0) +
        CARDS.reduce((acc, card) => acc + 0.2 * (t > c[card.cue] ? 1 - easeOutCubic(prog(t, c[card.cue], 0.6)) : 0), 0);

      for (const [panel, isLeft] of [[LP, true], [RP, false]]) {
        ctx.save();
        ctx.translate(isLeft ? -slide : slide, 0);
        ctx.globalAlpha = clamp(open);
        glass(ctx, chrome, panel.x, panel.y, panel.w, panel.h, {
          r: 22, border: isLeft ? 'red' : 'cyan', borderWidth: 2.5, fill: 'rgba(6,4,18,0.78)',
          glowColor: isLeft ? P.red : P.cyan, glowAlpha: 0.1, tint: isLeft ? P.red : P.cyan,
        });
        // Illusion wallpaper: a queasy bulging grid versus calm interference bands.
        ctx.save();
        roundRect(ctx, panel.x, panel.y, panel.w, panel.h, 22);
        ctx.clip();
        if (isLeft) {
          warpGrid(ctx, T, { alpha: 0.2, color: P.red, cell: 48, strength: 0.9, radius: 420, x0: panel.x, x1: panel.x + panel.w, y0: panel.y, y1: panel.y + panel.h });
          if (redFlash > 0) {
            ctx.fillStyle = rgba(P.red, Math.min(0.6, redFlash) * (0.7 + 0.3 * Math.sin(t * 38)));
            ctx.fillRect(panel.x, panel.y, panel.w, panel.h);
          }
        } else {
          gratings(ctx, T, { alpha: 0.1, color: P.cyan, gap: 16, x0: panel.x, x1: panel.x + panel.w, y0: panel.y, y1: panel.y + panel.h });
        }
        ctx.restore();

        label(ctx, isLeft ? 'BLIND INSTALLER' : 'CODE-FLUENT PRO', panel.x + 34, panel.y + 56, {
          family: FONT.display, weight: 900, size: 34, color: isLeft ? P.red : P.cyan, spacing: 2,
          glowColor: isLeft ? P.red : P.cyan,
        });
        label(ctx, isLeft ? 'COPIES WHAT WAS DONE LAST TIME' : 'UNDERSTANDS WHY IT IS DONE', panel.x + 36, panel.y + 86, {
          family: FONT.mono, weight: 700, size: 15, color: P.silver, spacing: 2,
        });

        // Act one: same hands, same pipe.
        const actOne = 1 - tween(t, c.inspector - 0.25, 0.45, easeInCubic);
        if (actOne > 0) {
          ctx.save();
          ctx.globalAlpha = clamp(open) * actOne;
          drawRun(ctx, s, panel, isLeft);
          ctx.restore();
        }
        ctx.restore();
      }

      // Act two: the inspection.
      CARDS.forEach((card, i) => {
        drawCard(ctx, s, LP, i, true, t - c[card.cue]);
        drawCard(ctx, s, RP, i, false, t - (c[card.cue] + 0.3));
      });

      // Rework bill versus a clean first walk.
      const billIn = tween(t, c.hit, 0.5, easeOutCubic);
      if (billIn > 0) {
        const total = BILL.reduce((acc, item) => acc + item.cost * easeInOutCubic(prog(t, c[item.cue] - 0.15, 0.5)), 0);
        const by = LP.y + 618;
        ctx.save();
        ctx.globalAlpha = billIn;
        label(ctx, 'REWORK BILL', LP.x + 36, by + 22, { family: FONT.mono, weight: 800, size: 18, color: P.red, spacing: 4 });
        const tick = total > 0 && total < 4500 ? Math.sin(t * 40) * 2 : 0;
        chromeText(ctx, chrome, money(-total), LP.x + 34, by + 128 + tick, {
          size: 88, variant: 'red', glowColor: P.red, glowAlpha: 0.8, align: 'left',
        });
        BILL.forEach((item, i) => {
          const pop = easeOutBack(prog(t, c[item.cue] - 0.15, 0.4));
          if (pop <= 0) return;
          chip(ctx, chrome, `${item.text}  ${money(-item.cost)}`, LP.x + LP.w - 30, by + 30 + i * 52, {
            size: 19, color: P.red, align: 'right', border: 'red', scale: pop,
          });
        });
        label(ctx, 'REWORK BILL', RP.x + 36, by + 22, { family: FONT.mono, weight: 800, size: 18, color: P.green, spacing: 4 });
        chromeText(ctx, chrome, '$0', RP.x + 34, by + 128, { size: 88, variant: 'green', glowColor: P.green, glowAlpha: 0.6, align: 'left' });
        ['PASSED · FIRST WALK', 'ON SCHEDULE', 'PROFIT INTACT'].forEach((text, i) => {
          const pop = easeOutBack(prog(t, c[BILL[i].cue] + 0.1, 0.4));
          if (pop <= 0) return;
          chip(ctx, chrome, text, RP.x + RP.w - 30, by + 30 + i * 52, {
            size: 19, color: P.green, align: 'right', border: 'green', scale: pop,
          });
        });
        ctx.restore();
      }

      // Mercury seam between the two worlds.
      const seam = [];
      const seamLen = tween(t, c.anyone - 0.3, 0.9, easeInOutCubic);
      for (let y = LP.y - 10; y <= lerp(LP.y - 10, LP.y + LP.h + 10, seamLen); y += 14) {
        seam.push([W / 2 + Math.sin(y * 0.021 + T * 2.2) * 7, y]);
      }
      tube(ctx, chrome, seam, 9, { variant: 'holo', glowColor: P.violet });

      drawTag(ctx, s);
    }
    ctx.restore();
  },
};
