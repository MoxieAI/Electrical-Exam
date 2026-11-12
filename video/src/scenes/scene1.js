// Scene 1 — The Wild West of Electricity.
// 1880s New York under a tangle of sparking wires, a pan to the gold-lit 1893
// World's Fair, then five rival rulebooks struck out and fused into the 1897
// National Electrical Code before the NFPA takes the torch in 1911.

import { P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeInCubic, easeOutExpo,
} from '../easing.js';
import {
  TAU, rgba, rng, hash, glow, neon, neonDraw, tube, chromeBlob, chromeText, kinetic, label, chip,
  roundRect, quadPoints, arcPoints, partial, pointAt, spark, lightning, flame, crossMark, boltPath,
  withCamera, typed, polyLength,
} from '../gfx.js';
import { moireRings } from '../cosmos.js';

const GROUND = 930;
const FAIR_X = 2300; // world offset of the Chicago set
const DECK = { x: FAIR_X + 960, y: -600 }; // where the rulebooks float

// ------------------------------------------------------------ set building

const rand = rng(1881);

const farBuildings = [];
for (let x = -140; x < 2100; ) {
  const w = 110 + rand() * 150;
  farBuildings.push({ x, w, h: 230 + rand() * 260 });
  x += w + rand() * 14;
}

const nearBuildings = [];
for (let x = -120; x < 2080; ) {
  const w = 96 + rand() * 96;
  const h = 150 + rand() * 250;
  nearBuildings.push({
    x, w, h,
    cols: Math.max(2, Math.floor(w / 30)),
    rows: Math.max(3, Math.floor(h / 44)),
    tank: rand() < 0.28,
    seed: rand() * 1000,
  });
  x += w + 2 + rand() * 8;
}
const burning = [nearBuildings[3], nearBuildings[10]];

const POLES = [150, 560, 980, 1400, 1800];
const ARMS = [0, 1, 2, 3, 4, 5].map((k) => ({ y: 452 + k * 36, half: 74 - k * 5 }));

const wires = [];
for (let p = 0; p < POLES.length - 1; p++) {
  for (let k = 0; k < ARMS.length; k++) {
    for (let n = 0; n < 2; n++) {
      const k2 = clamp(k + Math.round((rand() - 0.5) * 2.6), 0, ARMS.length - 1);
      wires.push({
        x0: POLES[p] + (rand() - 0.5) * 2 * ARMS[k].half,
        y0: ARMS[k].y,
        x1: POLES[p + 1] + (rand() - 0.5) * 2 * ARMS[k2].half,
        y1: ARMS[k2].y,
        sag: 18 + rand() * 80,
        phase: rand() * TAU,
        delay: rand() * 1.5,
        copper: rand() < 0.3,
      });
    }
  }
}
// Rogue runs that ignore the poles entirely: straight to rooftops and beyond.
for (let n = 0; n < 9; n++) {
  const from = POLES[(rand() * POLES.length) | 0];
  wires.push({
    x0: from, y0: 452 + rand() * 180,
    x1: from + (rand() < 0.5 ? -1 : 1) * (260 + rand() * 520), y1: 560 + rand() * 150,
    sag: 30 + rand() * 60, phase: rand() * TAU, delay: 0.6 + rand() * 1.4, copper: rand() < 0.5,
  });
}

const wirePoints = (w, time) => {
  const sag = w.sag * (1 + 0.09 * Math.sin(time * 1.3 + w.phase));
  return quadPoints(w.x0, w.y0, (w.x0 + w.x1) / 2, Math.max(w.y0, w.y1) + sag, w.x1, w.y1, 16);
};

const sparkEvents = Array.from({ length: 60 }, (_, n) => ({
  at: 1.0 + n * 0.3 + rand() * 0.2,
  wire: (rand() * wires.length) | 0,
  u: 0.15 + rand() * 0.7,
  seed: 100 + n * 17,
  big: rand() < 0.3,
}));

// The Fair is described as outlines; bulbs are strung along every one of them.
const fair = [];
const fairMass = [];
function block(x0, x1, yTop, cols = 0) {
  fair.push([[x0, 840], [x0, yTop], [x1, yTop], [x1, 840]]);
  fairMass.push([x0, yTop, x1 - x0, 840 - yTop]);
  for (let i = 1; i < cols; i++) {
    const x = lerp(x0, x1, i / cols);
    fair.push([[x, 834], [x, yTop + 16]]);
  }
}
// Administration Building: plinth, drum, dome, lantern.
block(770, 1150, 650, 10);
block(850, 1070, 566);
fair.push(arcPoints(960, 566, 112, Math.PI, TAU, 40).map(([x, y]) => [x, 566 + (y - 566) * 1.42]));
fair.push([[944, 410], [944, 378], [976, 378], [976, 410]]);
fair.push([[960, 378], [960, 326]]);
// Flanking palaces with arcades and corner pavilions.
for (const [x0, x1] of [[210, 700], [1220, 1710]]) {
  block(x0, x1, 712);
  for (let i = 0; i < 8; i++) {
    const cx = lerp(x0 + 36, x1 - 36, i / 7);
    fair.push(arcPoints(cx, 800, 22, Math.PI, TAU, 10).concat([[cx + 22, 838]]));
  }
  for (const px of [x0 + 40, x1 - 40]) {
    fair.push([[px - 34, 712], [px - 34, 668], [px + 34, 668], [px + 34, 712]]);
    fair.push(arcPoints(px, 668, 34, Math.PI, TAU, 14));
    fair.push([[px, 634], [px, 600]]);
  }
}
const WHEEL = { x: 1540, y: 462, r: 196 }; // the original Ferris Wheel
const bulbs = [];
for (const line of fair) {
  const steps = Math.max(2, Math.round(polyLength(line) / 15));
  for (let i = 0; i <= steps; i++) bulbs.push(pointAt(line, i / steps));
}
// Light the bulbs in a wave rolling outward from the dome.
bulbs.sort((a, b) => Math.hypot(a[0] - 960, a[1] - 600) - Math.hypot(b[0] - 960, b[1] - 600));

const BOOKS = [
  { lines: ['INSURANCE', 'RULES'], tint: '#5A1024' },
  { lines: ['ENGINEERS’', 'CODE'], tint: '#102A6A' },
  { lines: ['UTILITY', 'PRACTICE'], tint: '#0E4A46' },
  { lines: ['CITY', 'ORDINANCE'], tint: '#4A2E0A' },
  { lines: ['ARCHITECTS’', 'RULES'], tint: '#3A1466' },
].map((b, i) => ({
  ...b,
  x: DECK.x + (i - 2) * 300,
  y: DECK.y + [34, -22, -46, -22, 34][i],
  tilt: [-0.1, 0.05, -0.03, 0.07, 0.11][i],
}));

// ------------------------------------------------------------------ pieces

function drawBook(ctx, chrome, w, h, o) {
  const { tint, lines = [], alpha = 1, variant = 'chrome', hero = false, face = 'nec' } = o;
  ctx.save();
  ctx.globalAlpha *= alpha;
  // Page block peeking out on the right and bottom edges.
  roundRect(ctx, -w / 2 + 10, -h / 2 + 10, w, h, 8);
  ctx.fillStyle = chrome.pattern(ctx, 'chrome', 2.2, 0, 0);
  ctx.fill();
  roundRect(ctx, -w / 2, -h / 2, w, h, 10);
  const cover = ctx.createLinearGradient(-w / 2, -h / 2, w / 2, h / 2);
  cover.addColorStop(0, tint);
  cover.addColorStop(1, '#05040E');
  ctx.fillStyle = cover;
  ctx.fill();
  ctx.strokeStyle = chrome.pattern(ctx, variant, 1.8, 0, 0);
  ctx.lineWidth = hero ? 7 : 5;
  ctx.stroke();
  // Spine.
  ctx.fillStyle = chrome.pattern(ctx, variant, 1.4, 0, 0);
  ctx.fillRect(-w / 2 + 4, -h / 2 + 4, w * 0.11, h - 8);
  roundRect(ctx, -w / 2 + w * 0.2, -h / 2 + h * 0.08, w * 0.72, h * 0.84, 6);
  ctx.strokeStyle = 'rgba(255,255,255,0.22)';
  ctx.lineWidth = 1.5;
  ctx.stroke();

  const cx = w * 0.055;
  if (!hero) {
    lines.forEach((line, i) => {
      label(ctx, line, cx, -16 + i * 30, {
        family: FONT.mono, weight: 800, size: 19, align: 'center', color: P.silver, spacing: 1,
      });
    });
    label(ctx, '— 189X —', cx, 74, { family: FONT.mono, weight: 500, size: 13, align: 'center', color: P.steel });
  } else if (face === 'nec') {
    ['NATIONAL', 'ELECTRICAL', 'CODE'].forEach((line, i) => {
      label(ctx, line, cx, -118 + i * 36, {
        family: FONT.display, weight: 700, size: 25, align: 'center', color: P.white, spacing: 1,
      });
    });
    boltPath(ctx, cx, 34, 44);
    ctx.fillStyle = chrome.pattern(ctx, 'gold', 1.2, 0, 0);
    ctx.fill();
    chromeText(ctx, chrome, '1897', cx, 150, { size: 54, variant: 'gold', glowColor: P.yellow, glowAlpha: 0.5 });
  } else {
    chromeText(ctx, chrome, 'NFPA', cx, -62, { size: 50, variant: 'chrome', glowColor: P.cyan, glowAlpha: 0.5 });
    chromeText(ctx, chrome, '70', cx, 64, { size: 118, variant: 'gold', glowColor: P.yellow, glowAlpha: 0.6 });
    ['NATIONAL', 'ELECTRICAL CODE'].forEach((line, i) => {
      label(ctx, line, cx, 112 + i * 26, {
        family: FONT.mono, weight: 700, size: 17, align: 'center', color: P.silver, spacing: 2,
      });
    });
  }
  ctx.restore();
}

function drawNewYork(ctx, s, wireIn) {
  const { t, T, chrome, c } = s;

  // Hypnotic chrome moon.
  moireRings(ctx, 1500, 236, T, { count: 22, spacing: 15, inner: 112, alpha: 0.2, drift: 12, color: P.violet });
  chromeBlob(ctx, chrome, 1500, 236, 104, T, { wobble: 0.025, glowColor: P.violet, glowAlpha: 0.45, texScale: 2 });

  // Far skyline.
  for (const b of farBuildings) {
    const g = ctx.createLinearGradient(0, GROUND - b.h, 0, GROUND);
    g.addColorStop(0, '#171233');
    g.addColorStop(1, '#0A0818');
    ctx.fillStyle = g;
    ctx.fillRect(b.x, GROUND - b.h, b.w, b.h);
  }
  // Brooklyn Bridge tower (opened 1883) with its cable fans.
  ctx.save();
  ctx.fillStyle = '#120E2A';
  ctx.beginPath();
  ctx.rect(1600, 400, 132, 530);
  for (const ax of [1632, 1700]) {
    ctx.moveTo(ax - 20, 930);
    ctx.lineTo(ax - 20, 560);
    ctx.quadraticCurveTo(ax, 500, ax + 20, 560);
    ctx.lineTo(ax + 20, 930);
    ctx.closePath();
  }
  ctx.fill('evenodd');
  ctx.strokeStyle = 'rgba(190,200,240,0.3)';
  ctx.lineWidth = 1.2;
  ctx.beginPath();
  for (let i = 0; i < 9; i++) {
    ctx.moveTo(1600, 412);
    ctx.quadraticCurveTo(1480 - i * 26, 640 + i * 6, 1340 - i * 60, 700 + i * 8);
    ctx.moveTo(1732, 412);
    ctx.quadraticCurveTo(1852 + i * 26, 640 + i * 6, 1992 + i * 60, 700 + i * 8);
  }
  ctx.stroke();
  ctx.restore();

  // Near skyline.
  const fireUp = tween(t, c.fires, 0.9, easeOutCubic);
  for (const b of nearBuildings) {
    const top = GROUND - b.h;
    const onFire = burning.includes(b);
    const g = ctx.createLinearGradient(0, top, 0, GROUND);
    g.addColorStop(0, '#0E0B22');
    g.addColorStop(1, '#04030A');
    ctx.fillStyle = g;
    ctx.fillRect(b.x, top, b.w, b.h);
    ctx.fillStyle = 'rgba(150,165,230,0.4)';
    ctx.fillRect(b.x, top, b.w, 2);
    ctx.fillRect(b.x - 3, top + 9, b.w + 6, 1.5);
    if (b.tank) {
      ctx.fillStyle = '#0A0818';
      ctx.fillRect(b.x + b.w * 0.56, top - 34, 30, 28);
      ctx.fillRect(b.x + b.w * 0.56 + 4, top - 6, 3, 6);
      ctx.fillRect(b.x + b.w * 0.56 + 23, top - 6, 3, 6);
    }
    // Gaslit windows; on the burning blocks they turn to fire.
    const cw = b.w / b.cols;
    for (let r = 0; r < b.rows; r++) {
      for (let col = 0; col < b.cols; col++) {
        const id = b.seed + r * 13.7 + col * 5.1;
        const litUp = hash(id) < 0.34;
        if (!litUp && !(onFire && fireUp > 0)) continue;
        const flick = 0.55 + 0.45 * Math.sin(T * (2 + hash(id + 1) * 5) + id);
        const wx = b.x + col * cw + cw * 0.3;
        const wy = top + 24 + r * 44;
        if (wy > GROUND - 30) continue;
        if (onFire && hash(id + 2) < fireUp) {
          ctx.fillStyle = rgba(hash(id + 3) < 0.5 ? P.red : P.copper, 0.55 + 0.45 * flick);
        } else if (litUp) {
          ctx.fillStyle = rgba('#FFC870', 0.16 + 0.22 * flick);
        } else continue;
        ctx.fillRect(wx, wy, cw * 0.4, 20);
      }
    }
  }
  // Church spire.
  ctx.fillStyle = '#0B0920';
  ctx.beginPath();
  ctx.moveTo(660, GROUND);
  ctx.lineTo(660, 620);
  ctx.lineTo(700, 430);
  ctx.lineTo(740, 620);
  ctx.lineTo(740, GROUND);
  ctx.fill();
  ctx.strokeStyle = 'rgba(150,165,230,0.4)';
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  ctx.moveTo(660, 620);
  ctx.lineTo(700, 430);
  ctx.lineTo(740, 620);
  ctx.stroke();

  // Structure fires.
  if (fireUp > 0) {
    burning.forEach((b, i) => {
      const top = GROUND - b.h;
      glow(ctx, b.x + b.w / 2, top + 20, 300 * fireUp, P.red, 0.4 * fireUp);
      for (let n = 0; n < 4; n++) {
        flame(ctx, b.x + b.w * (0.15 + n * 0.24), top + 4, (34 + hash(i * 9 + n) * 30) * fireUp, T, i * 5 + n * 2.3);
      }
    });
  }

  // Telegraph poles bristling with crossarms.
  for (const px of POLES) {
    ctx.fillStyle = '#05040C';
    ctx.fillRect(px - 5, 428, 10, GROUND - 428);
    ctx.fillStyle = 'rgba(160,172,230,0.35)';
    ctx.fillRect(px - 5, 428, 2, GROUND - 428);
    for (const arm of ARMS) {
      ctx.fillStyle = '#05040C';
      ctx.fillRect(px - arm.half, arm.y - 3, arm.half * 2, 6);
      ctx.fillStyle = 'rgba(170,182,236,0.5)';
      for (let k = -2; k <= 2; k++) ctx.fillRect(px + (k * arm.half) / 2.4 - 2, arm.y - 9, 4, 6);
    }
  }

  // The tangle: every wire strings itself in, then sways.
  ctx.save();
  ctx.lineCap = 'round';
  for (const pass of [0, 1]) {
    ctx.beginPath();
    for (const w of wires) {
      if (w.copper !== Boolean(pass)) continue;
      const p = easeInOutCubic(prog(wireIn, w.delay, 1.1));
      if (p <= 0) continue;
      const pts = partial(wirePoints(w, T), p);
      pts.forEach(([x, y], i) => (i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
    }
    ctx.strokeStyle = pass ? rgba(P.copper, 0.8) : 'rgba(196,206,240,0.72)';
    ctx.lineWidth = pass ? 1.9 : 1.5;
    ctx.stroke();
  }
  ctx.restore();

  // Arcing faults.
  for (const e of sparkEvents) {
    const age = t - e.at;
    if (age < 0 || age > 0.5) continue;
    const [x, y] = pointAt(wirePoints(wires[e.wire], T), e.u);
    if (e.big && age < 0.22) {
      lightning(ctx, x, y, x + (hash(e.seed) - 0.5) * 190, y + 50 + hash(e.seed + 1) * 90,
        e.seed + Math.floor(age * 30), P.cyan, 2.4, 1 - age / 0.22);
    }
    spark(ctx, x, y, age, e.seed, e.big ? P.cyan : P.yellow, e.big ? 1.25 : 0.85);
  }
}

function drawFair(ctx, s, lightUp) {
  const { T } = s;
  const lit = easeInOutCubic(clamp(lightUp));
  ctx.save();
  ctx.translate(FAIR_X, 0);

  glow(ctx, 960, 620, 900 * lit, P.yellow, 0.22 * lit);

  // Ferris wheel turning behind the east palace.
  const spin = easeInOutCubic(clamp(lightUp / 2.6)) * 1.3;
  const wheelLit = easeOutCubic(prog(lightUp, 0.45, 0.6));
  ctx.save();
  ctx.strokeStyle = rgba('#3A3458', 0.9);
  ctx.lineWidth = 5;
  ctx.beginPath();
  ctx.moveTo(WHEEL.x, WHEEL.y);
  ctx.lineTo(WHEEL.x - 96, 840);
  ctx.moveTo(WHEEL.x, WHEEL.y);
  ctx.lineTo(WHEEL.x + 96, 840);
  ctx.stroke();
  ctx.restore();
  neon(ctx, arcPoints(WHEEL.x, WHEEL.y, WHEEL.r, 0, TAU, 60), P.yellow, 2.2, { alpha: 0.25 + 0.75 * wheelLit });
  neon(ctx, arcPoints(WHEEL.x, WHEEL.y, WHEEL.r - 22, 0, TAU, 60), P.yellow, 1.4, { alpha: 0.2 + 0.5 * wheelLit });
  for (let i = 0; i < 18; i++) {
    const a = spin + (i / 18) * TAU;
    const ex = WHEEL.x + Math.cos(a) * WHEEL.r;
    const ey = WHEEL.y + Math.sin(a) * WHEEL.r;
    neon(ctx, [[WHEEL.x, WHEEL.y], [ex, ey]], P.yellow, 1, { alpha: 0.15 + 0.3 * wheelLit, coreAlpha: 0 });
    glow(ctx, ex, ey, 20, P.yellow, 0.7 * wheelLit);
    ctx.fillStyle = rgba('#FFF6C0', 0.3 + 0.7 * wheelLit);
    ctx.fillRect(ex - 5, ey - 2, 10, 9);
  }

  // Building masses, so the stars don't show through.
  for (const [x, y, w, h] of fairMass) {
    const g = ctx.createLinearGradient(0, y, 0, y + h);
    g.addColorStop(0, rgba('#2A2140', 0.96));
    g.addColorStop(1, rgba('#0C0A1C', 0.98));
    ctx.fillStyle = g;
    ctx.fillRect(x, y, w, h);
  }
  ctx.beginPath();
  ctx.ellipse(960, 566, 112, 159, 0, Math.PI, TAU);
  ctx.fillStyle = rgba('#2A2140', 0.96);
  ctx.fill();

  // Lagoon.
  const water = ctx.createLinearGradient(0, 840, 0, 980);
  water.addColorStop(0, 'rgba(10,8,30,0.9)');
  water.addColorStop(1, 'rgba(3,2,10,0.95)');
  ctx.fillStyle = water;
  ctx.fillRect(-200, 840, 2320, 160);

  // Outlines, then their mirror image in the water.
  for (const mirror of [false, true]) {
    ctx.save();
    if (mirror) {
      ctx.translate(0, 1680);
      ctx.scale(1, -1);
      ctx.globalAlpha = 0.22;
    }
    fair.forEach((line, i) => {
      const p = prog(lightUp, 0.1 + (i / fair.length) * 0.9, 0.7);
      neonDraw(ctx, line, easeInOutCubic(p), P.yellow, 1.6, { alpha: 0.85, coreAlpha: 0.4, halo: mirror ? 0.5 : 1 });
    });
    ctx.restore();
  }

  // Tens of thousands of incandescent lamps, a wave at a time.
  const count = Math.floor(bulbs.length * easeInOutCubic(prog(lightUp, 0.15, 1.5)));
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  ctx.fillStyle = rgba(P.yellow, 0.16);
  ctx.beginPath();
  for (let i = 0; i < count; i++) {
    ctx.moveTo(bulbs[i][0] + 8, bulbs[i][1]);
    ctx.arc(bulbs[i][0], bulbs[i][1], 8, 0, TAU);
  }
  ctx.fill();
  ctx.fillStyle = '#FFF4B8';
  ctx.beginPath();
  for (let i = 0; i < count; i++) {
    const tw = 2.1 + 0.6 * Math.sin(T * 6 + i * 1.9);
    ctx.moveTo(bulbs[i][0] + tw, bulbs[i][1]);
    ctx.arc(bulbs[i][0], bulbs[i][1], tw, 0, TAU);
  }
  ctx.fill();
  // Shimmer on the lagoon.
  ctx.strokeStyle = rgba(P.yellow, 0.3 * lit);
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  for (let i = 0; i < 46; i++) {
    const wx = 120 + hash(i) * 1700 + Math.sin(T * 0.8 + i) * 16;
    const wy = 858 + hash(i + 50) * 90;
    const len = 20 + hash(i + 9) * 60;
    ctx.moveTo(wx, wy);
    ctx.lineTo(wx + len, wy);
  }
  ctx.stroke();
  ctx.restore();

  // Searchlight sweeping from the dome.
  if (lit > 0.5) {
    const beam = Math.sin(T * 0.9) * 0.5 - Math.PI / 2;
    const g = ctx.createLinearGradient(960, 330, 960 + Math.cos(beam) * 700, 330 + Math.sin(beam) * 700);
    g.addColorStop(0, rgba('#FFF4B8', 0.4 * (lit - 0.5) * 2));
    g.addColorStop(1, rgba('#FFF4B8', 0));
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.moveTo(960, 330);
    ctx.lineTo(960 + Math.cos(beam - 0.07) * 760, 330 + Math.sin(beam - 0.07) * 760);
    ctx.lineTo(960 + Math.cos(beam + 0.07) * 760, 330 + Math.sin(beam + 0.07) * 760);
    ctx.fill();
    ctx.restore();
  }
  ctx.restore();
}

function drawDeck(ctx, s) {
  const { t, T, chrome, c } = s;
  const merge = tween(t, c.one, 0.85, easeInOutCubic);
  const born = t - (c.one + 0.72);
  const heroIn = easeOutBack(prog(born, 0, 0.65));

  moireRings(ctx, DECK.x, DECK.y, T, {
    count: 30, spacing: 22, inner: 150, alpha: 0.16 + 0.2 * clamp(heroIn), drift: 18, color: P.yellow,
  });

  // Five rivals fly in, get struck out, and collapse into one point.
  if (merge < 1) {
    BOOKS.forEach((b, i) => {
      const arrive = easeOutBack(prog(t, c.united + 0.15 + i * 0.09, 0.6));
      if (arrive <= 0) return;
      const x = lerp(b.x, DECK.x, merge);
      const y = lerp(lerp(b.y + 620, b.y, arrive), DECK.y, merge);
      const bob = Math.sin(T * 1.6 + i * 1.3) * 7 * (1 - merge);
      ctx.save();
      ctx.translate(x, y + bob);
      ctx.rotate(b.tilt * (1 - merge) + merge * (i - 2) * 0.9);
      const sc = lerp(1, 0.25, merge);
      ctx.scale(sc, sc);
      drawBook(ctx, chrome, 200, 262, { tint: b.tint, lines: b.lines, alpha: 1 - easeInCubic(prog(merge, 0.7, 0.3)) });
      crossMark(ctx, 10, 0, 190, prog(t, c.five + 0.3 + i * 0.13, 0.42), P.red, 13);
      ctx.restore();
    });
  }

  // Fusion flash.
  const flash = prog(t, c.one + 0.62, 0.7);
  if (flash > 0 && flash < 1) {
    const out = easeOutExpo(flash);
    glow(ctx, DECK.x, DECK.y, 200 + 900 * out, '#FFFFFF', 0.9 * (1 - flash));
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    for (let k = 0; k < 3; k++) {
      ctx.strokeStyle = rgba(k === 1 ? P.cyan : P.yellow, 0.8 * (1 - flash));
      ctx.lineWidth = 6 - k * 1.5;
      ctx.beginPath();
      ctx.arc(DECK.x, DECK.y, 80 + out * (520 + k * 150), 0, TAU);
      ctx.stroke();
    }
    ctx.restore();
  }

  if (heroIn <= 0) return;
  // The Code itself.
  const torchIn = easeOutBack(prog(t, c.in1911, 0.7));
  const lightAt = c.in1911 + 0.85;
  const handoff = tween(t, lightAt, 0.6, easeInOutCubic);
  const aflame = easeOutCubic(prog(t, lightAt + 0.5, 0.5));
  const flipOut = easeInCubic(prog(t, c.creating, 0.24));
  const flipIn = easeOutBack(prog(t, c.creating + 0.24, 0.42));
  const face = flipOut >= 1 ? 'nfpa' : 'nec';
  const scaleX = flipOut < 1 ? 1 - flipOut : Math.max(0.02, flipIn);
  const breathe = 1 + 0.012 * Math.sin(T * 2.2);

  glow(ctx, DECK.x, DECK.y, 520, P.yellow, 0.22 * heroIn + 0.18 * aflame);
  glow(ctx, DECK.x, DECK.y, 340, P.cyan, 0.2 * heroIn);
  ctx.save();
  ctx.translate(DECK.x, DECK.y + Math.sin(T * 1.4) * 6);
  ctx.scale(heroIn * breathe * scaleX * 1.22, heroIn * breathe * 1.22);
  drawBook(ctx, chrome, 300, 390, { tint: '#1B1464', hero: true, face, variant: 'gold' });
  ctx.restore();

  // 1911: the NFPA arrives carrying the torch and passes the flame.
  if (torchIn > 0) {
    const tx = DECK.x + 470 + (1 - torchIn) * 620;
    const ty = DECK.y + 40;
    tube(ctx, chrome, [[tx, ty + 170], [tx, ty + 20]], 22, { variant: 'chrome' });
    tube(ctx, chrome, [[tx - 30, ty + 14], [tx + 30, ty + 14]], 16, { variant: 'gold' });
    flame(ctx, tx, ty + 2, 52, T, 3.1, P.yellow, P.copper);
    chromeText(ctx, chrome, 'NFPA', tx, ty + 250, { size: 44, glowColor: P.cyan, glowAlpha: 0.5, alpha: torchIn });
    label(ctx, '1911', tx, ty + 286, {
      family: FONT.mono, weight: 800, size: 22, align: 'center', color: P.yellow, alpha: clamp(torchIn), spacing: 3,
    });
    if (handoff > 0 && handoff < 1) {
      const arc = quadPoints(tx, ty - 40, DECK.x + 240, DECK.y - 460, DECK.x, DECK.y - 270, 30);
      const [fx, fy] = pointAt(arc, handoff);
      neon(ctx, partial(arc, handoff).slice(-10), P.yellow, 5, { alpha: 0.8 });
      flame(ctx, fx, fy + 16, 30, T, 7, P.yellow, P.copper);
    }
  }
  if (aflame > 0) {
    for (let k = -1; k <= 1; k++) {
      flame(ctx, DECK.x + k * 92, DECK.y - 240 + Math.abs(k) * 8, (44 - Math.abs(k) * 10) * aflame, T, k * 4 + 11, P.yellow, P.copper);
    }
  }
}

// ------------------------------------------------------------------- scene

export default {
  id: 'wild-west',
  name: 'THE WILD WEST OF ELECTRICITY',
  transcript:
    'In the 1880s, electricity was the Wild West. Bare wires, zero standards, and constant structure fires. ' +
    'By 1897, insurance underwriters and engineers united five competing rulebooks into one standard: ' +
    'the first National Electrical Code. In 1911, the NFPA took the torch, creating NFPA 70.',
  storyboardSeconds: 15,
  cues: {
    bare: 'Bare wires',
    zero: 'zero standards',
    fires: 'constant structure fires',
    by1897: 'By 1897',
    united: 'united five',
    five: 'five competing',
    one: 'into one standard',
    first: 'the first National',
    in1911: 'In 1911',
    creating: 'creating NFPA 70',
  },
  hud(c) {
    return {
      years: [
        [0, 1881, 0.1],
        [c.by1897 - 0.55, 1893, 1.1],
        [c.united, 1897, 0.9],
        [c.in1911, 1911, 0.9],
      ],
      codes: [
        [0, 'ARTICLE 90.1', 'PURPOSE OF THE CODE'],
        [c.creating + 0.25, 'NFPA 70', 'NATIONAL ELECTRICAL CODE'],
      ],
    };
  },

  draw(ctx, s) {
    const { t, T, chrome, cosmos, c } = s;
    const panFair = tween(t, c.by1897 - 0.6, 1.3, easeInOutCubic);
    const panDeck = tween(t, c.united - 0.1, 1.25, easeInOutCubic);
    const cam = {
      x: lerp(960, FAIR_X + 960, panFair),
      y: lerp(540, DECK.y + 60, panDeck),
      zoom: lerp(1.07, 1, tween(t, 0, 4, easeOutCubic)),
    };

    cosmos.draw(ctx, T, 'ember', { x: cam.x - 960, y: cam.y - 540 });

    withCamera(ctx, cam, () => {
      if (panFair < 1) drawNewYork(ctx, s, t - 0.2);
      if (panFair > 0 && panDeck < 1) drawFair(ctx, s, t - (c.by1897 + 0.15));
      if (panDeck > 0) drawDeck(ctx, s);
    });

    // ---- screen-space typography
    const nyOut = 1 - tween(t, c.by1897 - 0.7, 0.5, easeInCubic);
    if (nyOut > 0) {
      ctx.save();
      ctx.globalAlpha = nyOut;
      ctx.translate(-(1 - nyOut) * 200, 0);
      kinetic(ctx, chrome, '1880s', 110, 232, t - 0.15, { size: 150, align: 'left', glowColor: P.red, glowAlpha: 0.5 });
      const sub = 'ELECTRICITY WAS THE WILD WEST';
      label(ctx, typed(sub, tween(t, 0.7, 1.0, easeOutCubic)), 116, 296, {
        family: FONT.display, weight: 700, size: 34, color: P.white, spacing: 2, glowColor: P.red,
      });
      const tags = [
        ['BARE WIRES', c.bare, P.yellow, 116],
        ['ZERO STANDARDS', c.zero, P.cyan, 348],
        ['STRUCTURE FIRES', c.fires, P.red, 648],
      ];
      for (const [text, at, color, x] of tags) {
        const pop = easeOutBack(prog(t, at, 0.45));
        if (pop > 0) chip(ctx, chrome, text, x, 362, { size: 22, color, scale: pop, alpha: clamp(pop) });
      }
      ctx.restore();
    }

    const fairText = tween(t, c.by1897 + 0.35, 0.5, easeOutCubic) * (1 - tween(t, c.united - 0.2, 0.45, easeInCubic));
    if (fairText > 0) {
      ctx.save();
      ctx.globalAlpha = fairText;
      kinetic(ctx, chrome, '1893', 960, 196, t - (c.by1897 + 0.35), { size: 128, variant: 'gold', glowColor: P.yellow });
      label(ctx, 'WORLD’S COLUMBIAN EXPOSITION · CHICAGO', 960, 250, {
        family: FONT.display, weight: 700, size: 27, align: 'center', color: P.white, spacing: 3, glowColor: P.yellow,
      });
      label(ctx, 'THE WHITE CITY LIGHTS UP — AND THE STAKES GO NATIONAL', 960, 288, {
        family: FONT.mono, weight: 500, size: 18, align: 'center', color: P.yellow, spacing: 2,
      });
      ctx.restore();
    }

    if (panDeck > 0.4) {
      const topY = 118;
      const rivals = (1 - tween(t, c.one, 0.4, easeInCubic)) * tween(t, c.five - 0.1, 0.4, easeOutCubic);
      if (rivals > 0) {
        chip(ctx, chrome, '5 COMPETING RULEBOOKS', 960, topY, {
          size: 26, color: P.red, align: 'center', border: 'red', alpha: rivals, scale: 0.8 + 0.2 * rivals,
        });
      }
      const oneT = t - (c.one + 0.3);
      const oneOut = 1 - tween(t, c.in1911 - 0.3, 0.4, easeInCubic);
      if (oneT > 0 && oneOut > 0) {
        chip(ctx, chrome, 'ONE STANDARD', 960, topY, {
          size: 26, color: P.cyan, align: 'center', border: 'cyan', alpha: oneOut, scale: easeOutBack(prog(oneT, 0, 0.45)),
        });
      }
      const firstOut = 1 - tween(t, c.in1911 - 0.25, 0.35, easeInCubic);
      if (firstOut > 0) {
        ctx.save();
        ctx.globalAlpha = firstOut;
        kinetic(ctx, chrome, 'THE FIRST NATIONAL ELECTRICAL CODE', 960, 880, t - c.first, { size: 48, glowColor: P.yellow, spacing: 3 });
        ctx.restore();
      }
      const torchT = t - (c.in1911 + 0.1);
      if (torchT > 0) {
        chip(ctx, chrome, '1911', 960, topY, {
          size: 26, color: P.yellow, align: 'center', border: 'gold', scale: easeOutBack(prog(torchT, 0, 0.45)),
        });
        const born = t - (c.creating + 0.3);
        if (born <= 0) {
          kinetic(ctx, chrome, 'THE NFPA TAKES THE TORCH', 960, 880, torchT, { size: 48, glowColor: P.yellow, spacing: 3 });
        } else {
          ctx.save();
          ctx.globalAlpha = 1 - tween(born, 0, 0.25, easeInCubic);
          chromeText(ctx, chrome, 'THE NFPA TAKES THE TORCH', 960, 880, { size: 48, glowColor: P.yellow, spacing: 3 });
          ctx.restore();
          kinetic(ctx, chrome, 'NFPA 70 IS BORN', 960, 884, born - 0.2, { size: 60, variant: 'gold', glowColor: P.yellow, spacing: 4 });
        }
      }
    }
  },
};
