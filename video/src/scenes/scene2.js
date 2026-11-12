// Scene 2 — Evolution of the Living Code.
// The three-year revision cycle, then a run down the timeline: grounding-type
// receptacles, GFCI, AFCI, EV charging, solar microgrids, emergency disconnects.

import { P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeInCubic, easeInOutQuart,
} from '../easing.js';
import {
  TAU, rgba, hash, glow, neon, neonDraw, tube, chromeBlob, blobPath, chromeText, kinetic, label, chip,
  arcPoints, quadPoints, pointAt, boltPath, groundSymbol, withCamera, typed,
} from '../gfx.js';
import { tunnel, moireRings } from '../cosmos.js';

const TRACK_Y = 470;

// ------------------------------------------------------------------- icons
// Each icon draws itself around (0, 0) inside a ~125px radius. `t` is seconds
// since the node appeared; outlines draw on, then the icon loops.

const rectPts = (x, y, w, h) => [[x, y], [x + w, y], [x + w, y + h], [x, y + h], [x, y]];
const on = (t, start = 0, dur = 0.7) => easeInOutCubic(prog(t, start, dur));

function outlet(ctx, y, p, groundColor, T) {
  neonDraw(ctx, [[-17, y - 20], [-17, y + 6]], p, P.white, 4.5, { coreAlpha: 0 });
  neonDraw(ctx, [[17, y - 16], [17, y + 4]], p, P.white, 4.5, { coreAlpha: 0 });
  if (p > 0.6) {
    glow(ctx, 0, y + 24, 30, groundColor, 0.45 + 0.3 * Math.sin(T * 4));
    neon(ctx, arcPoints(0, y + 22, 8, 0, Math.PI, 10).concat([[-8, y + 16], [8, y + 16], [8, y + 22]]), groundColor, 3.4);
  }
}

function iconReceptacle(ctx, s, t, color) {
  const p = on(t);
  neonDraw(ctx, rectPts(-60, -112, 120, 224), p, P.silver, 3.5);
  outlet(ctx, -54, on(t, 0.3, 0.5), color, s.T);
  outlet(ctx, 56, on(t, 0.45, 0.5), color, s.T);
  ctx.fillStyle = rgba(P.silver, clamp(p));
  ctx.beginPath();
  ctx.arc(0, 0, 4, 0, TAU);
  ctx.fill();
  // The third wire: a dedicated path to earth.
  const run = [[8, 80], [92, 80], [92, 30]];
  neonDraw(ctx, run, on(t, 0.5, 0.4), color, 3);
  groundSymbol(ctx, 92, -26, 44, color, on(t, 0.9, 0.5), 3.4);
  neonDraw(ctx, [[92, 30], [92, -4]], on(t, 0.8, 0.25), color, 3);
  if (t > 1.1) {
    const u = easeInOutCubic(((t - 1.1) % 1.2) / 1.2);
    const [fx, fy] = pointAt([...run, [92, -4]], u);
    glow(ctx, fx, fy, 22, color, 0.9);
  }
}

function iconGfci(ctx, s, t) {
  const p = on(t);
  neonDraw(ctx, rectPts(-122, -96, 92, 192), p, P.silver, 3.5);
  outlet(ctx, -52, on(t, 0.3, 0.4), P.silver, 0);
  // TEST / RESET buttons.
  const loop = t > 0.45 ? ((t - 0.45) % 1.7) / 1.7 : 0;
  const tripped = t > 0.45 && loop > 0.36;
  ctx.fillStyle = rgba(P.yellow, clamp(p) * 0.9);
  ctx.fillRect(-106, -10, 24, 14);
  ctx.fillStyle = rgba(tripped ? P.red : '#55204A', clamp(p));
  ctx.fillRect(-70, -10, 24, 14);
  if (tripped) glow(ctx, -58, -3, 34, P.red, 0.8);
  neonDraw(ctx, [[-93, 40], [-93, 66]], on(t, 0.4, 0.4), P.white, 4.5, { coreAlpha: 0 });
  neonDraw(ctx, [[-59, 44], [-59, 64]], on(t, 0.4, 0.4), P.white, 4.5, { coreAlpha: 0 });

  // Current waveform: healthy sine, a leak to ground, then an instant trip.
  if (t > 0.45) {
    const x0 = -10;
    const x1 = 128;
    const faultX = lerp(x0, x1, 0.56);
    const head = lerp(x0, x1, easeInOutCubic(clamp(loop / 0.36)));
    const pts = [];
    for (let x = x0; x <= Math.min(head, faultX); x += 3) pts.push([x, -6 - Math.sin(((x - x0) / 26) * TAU * 0.5) * 38]);
    if (pts.length > 1) neon(ctx, pts, P.cyan, 3.2);
    if (tripped) {
      const flat = easeOutCubic(prog(loop, 0.36, 0.12));
      neon(ctx, [[faultX, -62], [faultX, 30]], P.red, 3, { alpha: 0.9 });
      neon(ctx, [[faultX, -6], [lerp(faultX, x1, flat), -6]], P.red, 3.2);
      const ring = prog(loop, 0.36, 0.5);
      ctx.save();
      ctx.globalCompositeOperation = 'lighter';
      for (let k = 0; k < 3; k++) {
        const rp = clamp(ring - k * 0.18);
        if (rp <= 0 || rp >= 1) continue;
        ctx.strokeStyle = rgba(P.cyan, 0.8 * (1 - rp));
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.arc(faultX, -6, 12 + easeOutCubic(rp) * 70, 0, TAU);
        ctx.stroke();
      }
      ctx.restore();
      label(ctx, 'TRIP', faultX + 10, 62, { family: FONT.mono, weight: 800, size: 22, color: P.red, glowColor: P.red });
    }
    label(ctx, '~5 mA LEAK', 58, -78, { family: FONT.mono, weight: 700, size: 15, color: P.cyan, align: 'center' });
  }
}

function iconAfci(ctx, s, t, color) {
  const p = on(t);
  // Breaker body and handle.
  neonDraw(ctx, rectPts(-124, -80, 64, 160), p, P.silver, 3.5);
  neonDraw(ctx, rectPts(-108, -34, 32, 52), on(t, 0.3, 0.4), color, 3);
  label(ctx, 'AFCI', -92, 62, { family: FONT.mono, weight: 800, size: 14, color: P.silver, align: 'center', alpha: clamp(p) });
  if (t < 0.4) return;
  // Arc signature: flattened "shoulders" at each zero crossing, full of hash.
  const x0 = -44;
  const x1 = 130;
  const drawn = on(t, 0.4, 0.7);
  const pts = [];
  const hot = [];
  for (let x = x0; x <= lerp(x0, x1, drawn); x += 2) {
    const th = ((x - x0) / 58) * TAU;
    let v = Math.sin(th);
    const shoulder = Math.abs(v) < 0.3;
    if (shoulder) v = (hash(x * 3.1 + Math.floor(s.T * 18)) - 0.5) * 0.7;
    const pt = [x, -4 - v * 46];
    pts.push(pt);
    if (shoulder) hot.push(pt);
  }
  neon(ctx, pts, P.cyan, 2.6, { alpha: 0.85 });
  ctx.fillStyle = rgba(color, 0.95);
  for (const [hx, hy] of hot) ctx.fillRect(hx - 1.5, hy - 1.5, 3, 3);
  // Detector locks on to a shoulder.
  if (t > 1.0) {
    const lock = easeOutBack(prog(t, 1.0, 0.45));
    const bx = lerp(130, x0 + 58, clamp(lock));
    neon(ctx, rectPts(bx - 22, -40, 44, 72), color, 2.4, { alpha: 0.6 + 0.4 * Math.sin(s.T * 9) });
    glow(ctx, bx, -4, 60, color, 0.35);
    label(ctx, 'ARC SIGNATURE', 44, 76, { family: FONT.mono, weight: 800, size: 15, color, align: 'center', alpha: clamp(lock) });
  }
}

function iconEv(ctx, s, t, color) {
  const p = on(t);
  const body = [
    [-118, 44], [-118, 18], [-86, 4], [-52, -36], [34, -36], [76, 2], [112, 10], [118, 44],
    [92, 44], [80, 26], [56, 26], [44, 44], [-40, 44], [-52, 26], [-76, 26], [-88, 44], [-118, 44],
  ];
  neonDraw(ctx, body, p, P.cyan, 3.4);
  neonDraw(ctx, arcPoints(-64, 48, 20, 0, TAU, 28), on(t, 0.3, 0.5), P.silver, 3.4);
  neonDraw(ctx, arcPoints(68, 48, 20, 0, TAU, 28), on(t, 0.3, 0.5), P.silver, 3.4);
  neonDraw(ctx, [[-44, -26], [-20, -26], [-20, 0], [-64, 0]], on(t, 0.4, 0.4), P.cyan, 2, { alpha: 0.6 });
  neonDraw(ctx, [[-8, -26], [28, -26], [52, 0], [-8, 0], [-8, -26]], on(t, 0.4, 0.4), P.cyan, 2, { alpha: 0.6 });
  // Battery filling.
  if (t > 0.7) {
    const fill = easeInOutCubic(((t - 0.7) % 2.2) / 2.2);
    for (let i = 0; i < 6; i++) {
      const lit = fill * 6 > i;
      ctx.fillStyle = rgba(lit ? P.green : '#1B2A4A', lit ? 0.95 : 0.7);
      ctx.fillRect(-58 + i * 21, 8, 16, 12);
    }
    glow(ctx, 0, 14, 90, P.green, 0.18 + 0.2 * fill);
  }
  // Cable up to the charging bolt.
  neonDraw(ctx, quadPoints(-104, 14, -150, -40, -96, -76, 16), on(t, 0.6, 0.6), color, 3);
  const beat = 1 + 0.12 * Math.sin(s.T * 6);
  glow(ctx, -70, -86, 56, color, 0.5 * clamp(p));
  boltPath(ctx, -70, -86, 30 * beat * clamp(p));
  ctx.fillStyle = s.chrome.pattern(ctx, 'gold', 1.2, 0, 0);
  ctx.fill();
}

function iconSolar(ctx, s, t, color) {
  const p = on(t);
  // Tilted PV module.
  const tl = [-76, -44];
  const tr = [36, -44];
  const br = [-6, 34];
  const bl = [-118, 34];
  neonDraw(ctx, [tl, tr, br, bl, tl], p, P.cyan, 3.2);
  for (let i = 1; i < 5; i++) {
    const u = i / 5;
    neonDraw(ctx, [[lerp(tl[0], tr[0], u), tl[1]], [lerp(bl[0], br[0], u), bl[1]]], on(t, 0.3, 0.5), P.cyan, 1.6, { alpha: 0.6, coreAlpha: 0 });
  }
  neonDraw(ctx, [[lerp(tl[0], bl[0], 0.5), -5], [lerp(tr[0], br[0], 0.5), -5]], on(t, 0.3, 0.5), P.cyan, 1.6, { alpha: 0.6, coreAlpha: 0 });
  // Sun.
  const sunP = easeOutBack(prog(t, 0.4, 0.5));
  if (sunP > 0) {
    glow(ctx, 84, -78, 70, color, 0.5);
    ctx.fillStyle = s.chrome.pattern(ctx, 'gold', 1, 0, 0);
    ctx.beginPath();
    ctx.arc(84, -78, 20 * sunP, 0, TAU);
    ctx.fill();
    for (let i = 0; i < 10; i++) {
      const a = (i / 10) * TAU + Math.sin(s.T * 0.8) * 0.3;
      const r0 = 28;
      const r1 = 38 + 5 * Math.sin(s.T * 5 + i);
      neon(ctx, [[84 + Math.cos(a) * r0, -78 + Math.sin(a) * r0], [84 + Math.cos(a) * r1 * sunP, -78 + Math.sin(a) * r1 * sunP]], color, 2.4);
    }
  }
  // Microgrid: home, storage and utility tie trading power.
  const nodes = [[-70, 92], [22, 104], [104, 60]];
  const links = [[[-56, 34], nodes[0]], [nodes[0], nodes[1]], [nodes[1], nodes[2]]];
  links.forEach((ln, i) => {
    neonDraw(ctx, ln, on(t, 0.7 + i * 0.15, 0.4), P.green, 2.4);
    if (t > 1.3) {
      const u = easeInOutCubic(((t - 1.3 + i * 0.3) % 1.3) / 1.3);
      const [fx, fy] = pointAt(ln, u);
      glow(ctx, fx, fy, 16, P.green, 0.9);
    }
  });
  nodes.forEach(([nx, ny], i) => {
    const k = easeOutBack(prog(t, 0.9 + i * 0.15, 0.4));
    if (k <= 0) return;
    const hex = arcPoints(nx, ny, 15 * k, Math.PI / 6, Math.PI / 6 + TAU, 6);
    ctx.fillStyle = 'rgba(5,4,16,0.95)';
    ctx.beginPath();
    hex.forEach(([x, y], n) => (n ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
    ctx.fill();
    neon(ctx, hex, P.green, 2.6);
  });
}

function iconDisconnect(ctx, s, t, color) {
  const p = on(t);
  neonDraw(ctx, rectPts(-66, -100, 116, 200), p, P.silver, 3.5);
  neonDraw(ctx, rectPts(-48, -82, 80, 44), on(t, 0.3, 0.4), color, 2.4);
  label(ctx, 'EMERGENCY', -8, -64, { family: FONT.mono, weight: 800, size: 11.5, color, align: 'center', alpha: clamp(p) });
  label(ctx, 'DISCONNECT', -8, -48, { family: FONT.mono, weight: 800, size: 11.5, color, align: 'center', alpha: clamp(p) });
  // Handle thrown from ON to OFF, on a loop.
  const loop = t > 0.9 ? ((t - 0.9) % 2.8) / 2.8 : 0;
  const thrown = t > 0.9 ? easeOutBack(prog(loop, 0.35, 0.16)) * (1 - easeInOutCubic(prog(loop, 0.86, 0.12))) : 0;
  const ang = lerp(-0.85, 0.85, thrown);
  const hx = 50 + Math.cos(ang) * 74;
  const hy = 10 + Math.sin(ang) * 74;
  tube(ctx, s.chrome, [[50, 10], [hx, hy]], 13, { variant: thrown > 0.5 ? 'red' : 'chrome', alpha: clamp(p) });
  ctx.fillStyle = rgba(thrown > 0.5 ? P.red : P.silver, clamp(p));
  ctx.beginPath();
  ctx.arc(hx, hy, 12, 0, TAU);
  ctx.fill();
  const live = 1 - clamp(thrown);
  glow(ctx, -8, 36, 60, P.yellow, 0.4 * live * clamp(p));
  boltPath(ctx, -8, 36, 30);
  ctx.fillStyle = live > 0.5 ? s.chrome.pattern(ctx, 'gold', 1, 0, 0) : rgba('#3A3F5A', clamp(p));
  ctx.fill();
  label(ctx, thrown > 0.5 ? 'OFF' : 'ON', -8, 90, {
    family: FONT.mono, weight: 800, size: 18, align: 'center', color: thrown > 0.5 ? P.red : P.green, alpha: clamp(p),
  });
}

const NODES = [
  { x: 0, year: 1923, tag: '1920s', title: 'GROUNDING TAKES HOLD', ref: 'ARTICLE 250', color: P.green, icon: iconReceptacle },
  { x: 760, year: 1971, tag: '1971', title: 'GFCI PROTECTION', ref: 'ARTICLE 210.8', color: P.cyan, icon: iconGfci },
  { x: 1520, year: 1999, tag: '1999', title: 'AFCI PROTECTION', ref: 'ARTICLE 210.12', color: P.magenta, icon: iconAfci },
  { x: 2360, year: 2023, tag: '2023', title: 'EV CHARGING', ref: 'ARTICLE 625', color: P.yellow, icon: iconEv },
  { x: 2940, year: 2026, tag: '2026', title: 'SOLAR MICROGRIDS', ref: 'ART. 690 · 705', color: P.yellow, icon: iconSolar },
  { x: 3520, year: 2026, tag: '2026', title: 'EMERGENCY DISCONNECTS', ref: 'ARTICLE 230.85', color: P.red, icon: iconDisconnect },
];

// Three-year edition ticks between nodes.
const TICKS = [];
for (let i = 0; i < NODES.length - 1; i++) {
  const a = NODES[i];
  const b = NODES[i + 1];
  for (let y = a.year + 3; y < b.year; y += 3) {
    const x = lerp(a.x, b.x, (y - a.year) / (b.year - a.year));
    if (x - a.x < 215 || b.x - x < 215) continue; // hidden behind a medallion
    const pitch = ((b.x - a.x) * 3) / (b.year - a.year);
    const n = (y - a.year) / 3;
    TICKS.push({ x, year: y, labelled: pitch > 70 || n % 2 === 0 });
  }
}

function drawNode(ctx, s, node, i, age, ping) {
  const e = easeOutBack(prog(age, 0, 0.55));
  if (e <= 0) return;
  const { T, chrome } = s;
  ctx.save();
  ctx.translate(node.x, TRACK_Y);
  // Shock rings as the node lands, and again when the narrator names it.
  for (const [base, start] of [[age, 0], [ping, 0]]) {
    for (let k = 0; k < 3; k++) {
      const rp = prog(base, start + k * 0.12, 0.9);
      if (rp <= 0 || rp >= 1) continue;
      ctx.save();
      ctx.globalCompositeOperation = 'lighter';
      ctx.strokeStyle = rgba(node.color, 0.7 * (1 - rp));
      ctx.lineWidth = 4 - k;
      ctx.beginPath();
      ctx.arc(0, 0, 190 + easeOutCubic(rp) * 190, 0, TAU);
      ctx.stroke();
      ctx.restore();
    }
  }
  ctx.scale(e, e);
  chromeBlob(ctx, chrome, 0, 0, 188, T, { wobble: 0.035, lobes: 6, seed: i * 1.7, glowColor: node.color, glowAlpha: 0.35, texScale: 2.4 });
  blobPath(ctx, 0, 0, 160, T, { wobble: 0.018, lobes: 5, seed: i + 3 });
  const well = ctx.createRadialGradient(0, -30, 10, 0, 0, 165);
  well.addColorStop(0, '#11103A');
  well.addColorStop(1, '#03020A');
  ctx.fillStyle = well;
  ctx.fill();
  ctx.strokeStyle = rgba(node.color, 0.55);
  ctx.lineWidth = 2;
  ctx.stroke();
  node.icon(ctx, s, age - 0.15, node.color);

  chromeText(ctx, chrome, node.tag, 0, -224, { size: 64, glowColor: node.color, glowAlpha: 0.6 });
  label(ctx, node.title, 0, 262, {
    family: FONT.display, weight: 700, size: 31, align: 'center', color: P.white, spacing: 1.5,
    alpha: tween(age, 0.35, 0.4, easeOutCubic), glowColor: node.color,
  });
  const refIn = easeOutBack(prog(age, 0.5, 0.45));
  if (refIn > 0) chip(ctx, chrome, node.ref, 0, 314, { size: 25, color: P.yellow, align: 'center', scale: refIn, border: 'gold' });
  ctx.restore();
}

// ECG heartbeat that resolves into a clean sine: blood, then physics.
function lifeline(ctx, x0, x1, y, p, T) {
  if (p <= 0) return;
  const mid = lerp(x0, x1, 0.5);
  const head = lerp(x0, x1, p);
  const blood = [];
  const physics = [];
  for (let x = x0; x <= head; x += 3) {
    if (x <= mid) {
      const u = ((x - x0) % 130) / 130;
      let v = 0;
      if (u > 0.3 && u < 0.36) v = -0.25;
      else if (u >= 0.36 && u < 0.42) v = 1;
      else if (u >= 0.42 && u < 0.48) v = -0.5;
      else if (u > 0.62 && u < 0.76) v = 0.2 * Math.sin(((u - 0.62) / 0.14) * Math.PI);
      blood.push([x, y - v * 62]);
    } else {
      physics.push([x, y - Math.sin(((x - mid) / 96) * TAU - T * 3) * 44 * clamp((x - mid) / 60)]);
    }
  }
  if (blood.length > 1) neon(ctx, blood, P.red, 3.4);
  if (physics.length > 1) neon(ctx, physics, P.cyan, 3.4);
  glow(ctx, head, y, 40, head <= mid ? P.red : P.cyan, 0.7 * (1 - prog(p, 0.97, 0.03)));
}

export default {
  id: 'living-code',
  name: 'EVOLUTION OF THE LIVING CODE',
  transcript:
    "Updated every three years, the NEC isn't a dusty textbook—it's a living blueprint written in blood and physics. " +
    "From early grounding rules to GFCIs in the seventies, AFCIs, and today's 2023 and 2026 standards for EVs, " +
    'solar, and smart grids, the code evolves alongside human invention.',
  storyboardSeconds: 17,
  cues: {
    dusty: "isn't a dusty",
    living: "it's a living",
    blood: 'written in blood',
    n0: 'From early grounding',
    n1: 'GFCIs',
    n2: 'AFCIs',
    n3: "today's 2023",
    y2026: '2026 standards',
    evs: 'EVs',
    solar: 'solar',
    grids: 'smart grids',
    evolves: 'the code evolves',
  },
  hud(c) {
    return {
      years: [
        [c.n0 - 0.3, 1923, 0.8],
        [c.n1 - 0.1, 1971, 0.8],
        [c.n2 - 0.1, 1999, 0.75],
        [c.n3 - 0.1, 2023, 0.9],
        [c.y2026, 2026, 0.6],
      ],
      codes: [
        [0.2, 'NFPA 70', 'REVISED EVERY 3 YEARS'],
        [c.n0, 'ARTICLE 250', 'GROUNDING + BONDING'],
        [c.n1, 'ARTICLE 210.8', 'GFCI PROTECTION FOR PERSONNEL'],
        [c.n2, 'ARTICLE 210.12', 'ARC-FAULT CIRCUIT INTERRUPTERS'],
        [c.n3 + 0.3, 'ARTICLE 625', 'EV POWER TRANSFER SYSTEMS'],
        [c.solar, 'ARTICLE 690', 'SOLAR PHOTOVOLTAIC SYSTEMS'],
        [c.grids, 'ARTICLE 230.85', 'EMERGENCY DISCONNECTS'],
      ],
    };
  },

  draw(ctx, s) {
    const { t, T, chrome, cosmos, c } = s;

    // Camera run: one eased leg per node, then a pull-back over the whole line.
    const legs = [
      [c.n0 - 0.45, 0.8, NODES[0].x, 1],
      [c.n1 - 0.35, 0.7, NODES[1].x, 1],
      [c.n2 - 0.35, 0.7, NODES[2].x, 1],
      [c.n3 - 0.3, 0.9, (NODES[2].x + NODES[5].x) / 2, 0.74], // AFCI through to today, together
      [c.evolves - 0.2, 1.2, 1760, 0.43],
    ];
    let camX = -900;
    let zoom = 0.55;
    let speed = 0;
    for (const [at, dur, x, z] of legs) {
      const k = tween(t, at, dur, easeInOutQuart);
      camX = lerp(camX, x, k);
      zoom = lerp(zoom, z, k);
      speed = Math.max(speed, Math.sin(prog(t, at, dur) * Math.PI));
    }

    cosmos.draw(ctx, T, 'tide', { x: camX * 0.5, y: 0 });
    tunnel(ctx, 960, TRACK_Y, T + camX * 0.0016, { alpha: 0.2 + 0.2 * speed, speed: 0.4 });

    // ---- intro: the three-year cycle and the living blueprint
    const introOut = 1 - tween(t, c.n0 - 0.5, 0.45, easeInCubic);
    if (introOut > 0) {
      ctx.save();
      ctx.globalAlpha = introOut;
      ctx.translate(960, 470);
      ctx.scale(0.7 + 0.3 * introOut, 0.7 + 0.3 * introOut);
      ctx.translate(-960, -470);

      // Cycle dial.
      const dx = 470;
      const dy = 420;
      const dialIn = easeOutBack(prog(t, 0.2, 0.6));
      const STEP = 0.8;
      const steps = Math.floor(Math.max(0, t - 0.6) / STEP);
      const turn = steps + easeOutBack(prog(Math.max(0, t - 0.6) - steps * STEP, 0, 0.5));
      const active = ((Math.round(turn - 0.2) % 3) + 3) % 3;
      if (dialIn > 0) {
        ctx.save();
        ctx.translate(dx, dy);
        ctx.scale(dialIn, dialIn);
        moireRings(ctx, 0, 0, T, { count: 16, spacing: 13, inner: 214, alpha: 0.22, drift: 8, color: P.cyan });
        for (let i = 0; i < 3; i++) {
          const a0 = -Math.PI / 2 + (i * TAU) / 3 + 0.1;
          const lit = i === active;
          tube(ctx, chrome, arcPoints(0, 0, 190, a0, a0 + TAU / 3 - 0.2, 30), lit ? 26 : 18, {
            variant: lit ? 'holo' : 'chrome', glowColor: lit ? P.cyan : null,
          });
        }
        // Sweeping hand.
        const ha = -Math.PI / 2 + (turn * TAU) / 3 + TAU / 6;
        glow(ctx, Math.cos(ha) * 190, Math.sin(ha) * 190, 60, P.yellow, 0.8);
        chromeBlob(ctx, chrome, Math.cos(ha) * 190, Math.sin(ha) * 190, 20, T * 2, { variant: 'gold', glowColor: null, wobble: 0.08 });
        chromeText(ctx, chrome, '3', 0, 34, { size: 178, glowColor: P.cyan });
        label(ctx, 'YEAR CYCLE', 0, 86, { family: FONT.mono, weight: 800, size: 24, align: 'center', color: P.cyan, spacing: 5 });
        ctx.restore();
        const stages = [['PUBLIC INPUT', 0.5, -246], ['PUBLIC COMMENT', 258, 164], ['NEW EDITION', -258, 164]];
        stages.forEach(([text, ox, oy], i) => {
          label(ctx, text, dx + ox, dy + oy, {
            family: FONT.mono, weight: 800, size: 19, align: 'center', spacing: 2,
            color: i === active ? P.yellow : P.steel, alpha: clamp(dialIn), glowColor: i === active ? P.yellow : null,
          });
        });
        // Edition strip: one step per cycle.
        const editions = [2008, 2011, 2014, 2017, 2020, 2023, 2026];
        const at = Math.min(editions.length - 1, Math.floor(turn / 1.0));
        editions.forEach((y, i) => {
          const ex = dx - 300 + i * 100;
          const hit = i === at;
          label(ctx, String(y), ex, dy + 262, {
            family: FONT.mono, weight: hit ? 800 : 500, size: hit ? 24 : 18, align: 'center',
            color: hit ? P.white : i < at ? P.silver : P.steel, alpha: clamp(dialIn) * (i <= at ? 1 : 0.5),
            glowColor: hit ? P.cyan : null,
          });
        });
      }

      // Statement block.
      const sx = 1310;
      const dustyIn = tween(t, c.dusty, 0.4, easeOutCubic);
      label(ctx, 'NOT A DUSTY TEXTBOOK', sx, 250, {
        family: FONT.display, weight: 700, size: 40, align: 'center', color: P.steel, alpha: dustyIn, spacing: 2,
      });
      neonDraw(ctx, [[sx - 390, 238], [sx + 390, 238]], tween(t, c.dusty + 0.55, 0.4), P.red, 5);
      kinetic(ctx, chrome, 'A LIVING', sx, 384, t - c.living, { size: 100, glowColor: P.cyan });
      kinetic(ctx, chrome, 'BLUEPRINT', sx, 496, t - (c.living + 0.25), { size: 100, variant: 'holo', glowColor: P.magenta });
      lifeline(ctx, sx - 420, sx + 420, 620, tween(t, c.blood - 0.1, 1.5, easeInOutCubic), T);
      const cap = tween(t, c.blood + 0.2, 0.4, easeOutCubic);
      label(ctx, 'WRITTEN IN', sx - 250, 742, { family: FONT.mono, weight: 700, size: 25, align: 'center', color: P.silver, alpha: cap, spacing: 3 });
      label(ctx, 'BLOOD', sx - 80, 742, { family: FONT.mono, weight: 800, size: 25, align: 'center', color: P.red, alpha: cap, spacing: 3, glowColor: P.red });
      label(ctx, '+', sx + 12, 742, { family: FONT.mono, weight: 700, size: 25, align: 'center', color: P.silver, alpha: cap });
      label(ctx, 'PHYSICS', sx + 132, 742, { family: FONT.mono, weight: 800, size: 25, align: 'center', color: P.cyan, alpha: cap, spacing: 3, glowColor: P.cyan });
      ctx.restore();
    }

    // ---- the timeline world
    const worldIn = tween(t, c.n0 - 0.45, 0.5, easeOutCubic);
    if (worldIn > 0) {
      ctx.save();
      ctx.globalAlpha = worldIn;
      withCamera(ctx, { x: camX, y: TRACK_Y, zoom, screenY: TRACK_Y }, () => {
        tube(ctx, chrome, [[-700, TRACK_Y], [4200, TRACK_Y]], 12, { variant: 'chrome', glowColor: P.cyan });
        for (const tick of TICKS) {
          ctx.fillStyle = 'rgba(200,214,255,0.75)';
          ctx.fillRect(tick.x - 1.5, TRACK_Y + 14, 3, 20);
          if (tick.labelled) {
            label(ctx, String(tick.year), tick.x, TRACK_Y + 60, {
              family: FONT.mono, weight: 700, size: 17, align: 'center', color: P.silver, spacing: 1,
            });
          }
        }
        // Current racing down the line once everything is connected.
        const flow = t - c.evolves;
        if (flow > 0) {
          for (let k = 0; k < 5; k++) {
            const u = easeInOutCubic(((flow * 0.55 + k * 0.2) % 1));
            glow(ctx, lerp(-200, 3720, u), TRACK_Y, 70, P.cyan, 0.8);
          }
        }
        const appear = [c.n0 + 0.1, c.n1 - 0.05, c.n2 - 0.05, c.n3 + 0.3, c.y2026 + 0.1, lerp(c.y2026, c.evs, 0.55)];
        const pings = [1e9, 1e9, 1e9, c.evs, c.solar, c.grids];
        NODES.forEach((node, i) => drawNode(ctx, s, node, i, t - appear[i], t - pings[i]));
      });
      ctx.restore();
    }

    // ---- closing statement over the pull-back
    const endT = t - (c.evolves + 0.35);
    if (endT > 0) {
      kinetic(ctx, chrome, 'THE CODE EVOLVES', 960, 190, endT, { size: 88, glowColor: P.cyan, spacing: 2 });
      label(ctx, typed('ALONGSIDE HUMAN INVENTION', tween(endT, 0.5, 0.8, easeOutCubic)), 960, 250, {
        family: FONT.display, weight: 700, size: 30, align: 'center', color: P.white, spacing: 5, glowColor: P.magenta,
      });
      label(ctx, typed('EVERY REVISION ANSWERS A HAZARD THE LAST EDITION NEVER SAW', tween(endT, 0.9, 1.0, easeOutCubic)), 960, 742, {
        family: FONT.mono, weight: 700, size: 22, align: 'center', color: P.cyan, spacing: 3,
      });
    }
  },
};
