// Residential map 5/9 — wiring methods: Article 300 and the cable articles
// 320, 330, 334, 338 and 340, with Article 518 as the line where dwelling
// practice stops. Inset: bored holes and nail plates. Lineup: the five cable
// types in cross-section.

import { P, FONT } from '../../config.js';
import { clamp, prog, tween, easeOutBack, easeOutCubic, easeInOutCubic } from '../../easing.js';
import { TAU, rgba, glass, label, neon, glow, chromeText, roundRect } from '../../gfx.js';
import { chapter, win, dim, pin } from '../../house/chapter.js';
import { GROUND, TRENCH_Y, WELL } from '../../house/world.js';

const INSET = { x: 40, y: 560, w: 700, h: 372 };
const LINEUP = { x: 40, y: 560, w: 1360, h: 372 };

// Plan view of a stud: a cable through a bored hole, a screw from the face.
function stud(ctx, chrome, x, y, holeFromFace, plate, p, ok) {
  const S = 40; // px per inch
  const w = 1.5 * S;
  const h = 3.5 * S;
  const e = easeOutCubic(clamp(p));
  ctx.save();
  ctx.globalAlpha *= e;
  // Drywall face.
  ctx.fillStyle = 'rgba(200,206,230,0.35)';
  ctx.fillRect(x - 110, y - 22, w + 220, 20);
  label(ctx, 'DRYWALL', x - 104, y - 30, { family: FONT.mono, weight: 700, size: 12, color: P.steel, spacing: 1 });
  // Stud (wood).
  ctx.fillStyle = 'rgba(217,119,54,0.28)';
  ctx.fillRect(x, y, w, h);
  ctx.strokeStyle = rgba(P.copper, 0.9);
  ctx.lineWidth = 2;
  ctx.strokeRect(x, y, w, h);
  if (plate) {
    ctx.fillStyle = chrome.pattern(ctx, 'chrome', 1.2, 0, 0);
    ctx.fillRect(x - 10, y - 2, w + 20, 10);
    label(ctx, '1/16 IN STEEL PLATE', x + w + 18, y + 10, { family: FONT.mono, weight: 800, size: 13, color: P.silver, spacing: 1 });
  }
  // Bored hole with the cable passing through it.
  const r = 0.45 * S;
  const cy = y + holeFromFace * S + r;
  ctx.fillStyle = 'rgba(4,3,12,0.95)';
  ctx.beginPath();
  ctx.arc(x + w / 2, cy, r, 0, TAU);
  ctx.fill();
  neon(ctx, [[x - 100, cy], [x + w + 100, cy]], P.yellow, 7, { coreAlpha: 0.4 });
  // Dimension from the face to the edge of the hole.
  const dimX = x - 40;
  neon(ctx, [[dimX, y], [dimX, cy - r]], P.cyan, 2, { coreAlpha: 0.5 });
  neon(ctx, [[dimX - 8, y], [dimX + 8, y]], P.cyan, 2, { coreAlpha: 0.5 });
  neon(ctx, [[dimX - 8, cy - r], [dimX + 8, cy - r]], P.cyan, 2, { coreAlpha: 0.5 });
  label(ctx, `${holeFromFace === 1.25 ? '1¼' : '¾'} IN`, dimX - 12, (y + cy - r) / 2 + 6, {
    family: FONT.mono, weight: 800, size: 15, align: 'right', color: P.cyan,
  });
  // A drywall screw: 1 in long, it stops at the plate or short of the cable.
  const screwP = easeInOutCubic(prog(p, 0.4, 0.5));
  const tip = y - 22 + (plate ? 26 : 1.15 * S) * screwP;
  neon(ctx, [[x + w / 2, y - 60], [x + w / 2, tip]], P.silver, 4, { coreAlpha: 0.6 });
  if (screwP >= 1) glow(ctx, x + w / 2, tip, 26, ok ? P.green : P.red, 0.8);
  ctx.restore();
}

function studInset(ctx, view) {
  const { t, c, chrome } = view;
  const appear = win(t, c.bored - 0.3, c.pick - 0.35);
  if (appear <= 0) return;
  const { x, y, w, h } = INSET;
  ctx.save();
  ctx.globalAlpha = appear;
  glass(ctx, chrome, x, y, w, h, { r: 16, border: 'cyan', borderWidth: 1.8, fill: 'rgba(4,8,24,0.92)', glowColor: P.cyan, glowAlpha: 0.1 });
  label(ctx, '300.4(A)(1) · BORED HOLES IN WOOD', x + 24, y + 38, { family: FONT.mono, weight: 800, size: 18, color: P.cyan, spacing: 2 });
  stud(ctx, chrome, x + 170, y + 120, 1.25, false, prog(t, c.bored, 1.1), true);
  label(ctx, 'HOLE EDGE ≥ 1¼ IN BACK', x + 60, y + h - 26, { family: FONT.mono, weight: 700, size: 14, color: P.green, spacing: 1 });
  const plateP = prog(t, c.plate - 0.1, 1.0);
  stud(ctx, chrome, x + 490, y + 120, 0.75, plateP > 0.3, plateP, true);
  label(ctx, 'CLOSER? NAIL PLATE IT', x + 400, y + h - 26, { family: FONT.mono, weight: 700, size: 14, color: P.green, alpha: clamp(plateP * 2), spacing: 1 });
  ctx.restore();
}

// Cable cross-sections.
const conductor = (ctx, x, y, r, color, bare = false) => {
  ctx.beginPath();
  ctx.arc(x, y, r, 0, TAU);
  ctx.fillStyle = color;
  ctx.fill();
  if (!bare) {
    ctx.beginPath();
    ctx.arc(x, y, r * 0.45, 0, TAU);
    ctx.fillStyle = '#D97736';
    ctx.fill();
  }
};

const CABLES = [
  {
    key: 'nm', name: 'NM-B', art: 'ART. 334', note: '60°C AMPACITY · DRY',
    draw(ctx) {
      roundRect(ctx, -78, -32, 156, 64, 30);
      ctx.fillStyle = '#E8E2B8';
      ctx.fill();
      ctx.fillStyle = 'rgba(240,236,220,0.6)';
      ctx.fillRect(-60, -18, 120, 36);
      conductor(ctx, -36, 0, 17, '#1A1A22');
      conductor(ctx, 36, 0, 17, '#F2F2F2');
      conductor(ctx, 0, 0, 8, '#D97736', true);
    },
  },
  {
    key: 'ac', name: 'AC', art: 'ART. 320', note: 'ARMOR + BONDING STRIP',
    draw(ctx, chrome) {
      ctx.beginPath();
      ctx.arc(0, 0, 60, 0, TAU);
      ctx.fillStyle = chrome.pattern(ctx, 'chrome', 1.1, 0, 0);
      ctx.fill();
      ctx.strokeStyle = 'rgba(4,3,12,0.8)';
      ctx.lineWidth = 3;
      for (let i = 0; i < 14; i++) {
        const a = (i / 14) * TAU;
        ctx.beginPath();
        ctx.moveTo(Math.cos(a) * 46, Math.sin(a) * 46);
        ctx.lineTo(Math.cos(a + 0.25) * 60, Math.sin(a + 0.25) * 60);
        ctx.stroke();
      }
      ctx.beginPath();
      ctx.arc(0, 0, 44, 0, TAU);
      ctx.fillStyle = '#0A0A18';
      ctx.fill();
      conductor(ctx, -18, -4, 17, '#1A1A22');
      conductor(ctx, 18, -4, 17, '#F2F2F2');
      ctx.fillStyle = '#C9CEE0';
      ctx.fillRect(-14, 24, 28, 6);
    },
  },
  {
    key: 'mc', name: 'MC', art: 'ART. 330', note: 'ARMOR + GREEN EGC',
    draw(ctx, chrome) {
      ctx.beginPath();
      for (let i = 0; i <= 64; i++) {
        const a = (i / 64) * TAU;
        const r = 60 + 4 * Math.sin(a * 16);
        if (i === 0) ctx.moveTo(Math.cos(a) * r, Math.sin(a) * r);
        else ctx.lineTo(Math.cos(a) * r, Math.sin(a) * r);
      }
      ctx.fillStyle = chrome.pattern(ctx, 'chrome', 1.1, 0, 0);
      ctx.fill();
      ctx.beginPath();
      ctx.arc(0, 0, 46, 0, TAU);
      ctx.fillStyle = '#0A0A18';
      ctx.fill();
      conductor(ctx, -18, -10, 15, '#1A1A22');
      conductor(ctx, 18, -10, 15, '#F2F2F2');
      conductor(ctx, 0, 20, 15, '#2EE8A0');
    },
  },
  {
    key: 'se', name: 'SER', art: 'ART. 338', note: 'SERVICES + FEEDERS',
    draw(ctx) {
      ctx.beginPath();
      ctx.arc(0, 0, 62, 0, TAU);
      ctx.fillStyle = '#6E7286';
      ctx.fill();
      conductor(ctx, -22, -16, 20, '#1A1A22');
      conductor(ctx, 22, -16, 20, '#D8243E');
      conductor(ctx, 0, 22, 20, '#F2F2F2');
      conductor(ctx, 34, 26, 9, '#D97736', true);
    },
  },
  {
    key: 'uf', name: 'UF-B', art: 'ART. 340', note: 'DIRECT BURIAL · WET',
    draw(ctx) {
      roundRect(ctx, -80, -34, 160, 68, 26);
      ctx.fillStyle = '#5A5E72';
      ctx.fill();
      conductor(ctx, -40, 0, 17, '#1A1A22');
      conductor(ctx, 40, 0, 17, '#F2F2F2');
      conductor(ctx, 0, 0, 8, '#D97736', true);
    },
  },
];

function cableLineup(ctx, view) {
  const { t, c, chrome } = view;
  const appear = win(t, c.pick - 0.15);
  if (appear <= 0) return;
  const { x, y, w, h } = LINEUP;
  const at = { nm: c.nm, ac: c.acmc, mc: c.acmc + 0.25, se: c.se, uf: c.uf };
  ctx.save();
  ctx.globalAlpha = appear;
  glass(ctx, chrome, x, y, w, h, { r: 16, border: 'chrome', borderWidth: 1.8, fill: 'rgba(4,6,22,0.9)', glowColor: P.violet, glowAlpha: 0.1 });
  label(ctx, 'PICK THE CABLE · CROSS-SECTIONS', x + 24, y + 38, { family: FONT.mono, weight: 800, size: 18, color: P.cyan, spacing: 2 });
  CABLES.forEach((cable, i) => {
    const age = t - at[cable.key];
    const pop = easeOutBack(prog(age, 0, 0.55));
    const cx = x + 136 + i * 272;
    const cy = y + 168;
    if (pop > 0) {
      glow(ctx, cx, cy, 130, cable.key === 'nm' ? P.yellow : P.cyan, 0.2 * clamp(pop));
      ctx.save();
      ctx.translate(cx, cy);
      ctx.scale(pop, pop);
      cable.draw(ctx, chrome);
      ctx.restore();
    }
    const tp = tween(age, 0.25, 0.4, easeOutCubic);
    chromeText(ctx, chrome, cable.name, cx, y + 278, { size: 34, glowColor: P.cyan, alpha: tp });
    label(ctx, cable.art, cx, y + 310, { family: FONT.mono, weight: 800, size: 17, align: 'center', color: P.yellow, alpha: tp, spacing: 1 });
    label(ctx, cable.note, cx, y + 338, { family: FONT.mono, weight: 700, size: 13, align: 'center', color: P.silver, alpha: tp, spacing: 1 });
  });
  // Article 518: assembly occupancies are not dwellings.
  const stamp = easeOutBack(prog(t, c.a518, 0.5));
  if (stamp > 0) {
    ctx.save();
    ctx.translate(x + w / 2, y + h / 2 + 10);
    ctx.rotate(-0.06);
    ctx.scale(0.8 + 0.2 * stamp, 0.8 + 0.2 * stamp);
    ctx.globalAlpha *= clamp(stamp);
    roundRect(ctx, -430, -52, 860, 104, 14);
    ctx.fillStyle = 'rgba(40,2,14,0.92)';
    ctx.fill();
    ctx.strokeStyle = P.red;
    ctx.lineWidth = 4;
    ctx.stroke();
    label(ctx, 'ART. 518 · 100+ PERSONS · NOT A DWELLING', 0, -6, { family: FONT.mono, weight: 800, size: 28, align: 'center', color: '#FFFFFF', spacing: 1.5 });
    label(ctx, '518.4 LIMITS WHICH WIRING METHODS YOU MAY USE', 0, 30, { family: FONT.mono, weight: 700, size: 17, align: 'center', color: '#FFC2CF', spacing: 1.5 });
    ctx.restore();
  }
  ctx.restore();
}

export default chapter({
  id: 'wiring-methods',
  part: 5,
  name: 'CHOOSING THE WIRING METHOD',
  title: 'WIRING METHODS',
  kicker: 'ART. 300 · 334 · 320 · 330 · 338 · 340 · 518',
  glow: P.violet,
  transcript:
    'Article 300 governs every wiring method: all conductors of a circuit run together, ' +
    'holes bored an inch and a quarter back from the stud face or covered with a steel plate, ' +
    'and the right burial depth underground. Then pick the cable. ' +
    'Type NM, Article 334, is the dwelling workhorse, but its ampacity stops at the sixty-degree column. ' +
    'AC and MC, Articles 320 and 330, add metal armor where the cable needs protection. ' +
    'SE, Article 338, carries services and feeders. UF, Article 340, goes straight into the ground. ' +
    'And if the job is a clubhouse for a hundred people, Article 518 changes the rules.',
  cues: {
    a300: 'Article 300',
    together: 'run together',
    bored: 'an inch and a quarter',
    plate: 'steel plate',
    burial: 'burial depth',
    pick: 'pick the cable',
    nm: 'Type NM',
    sixty: 'sixty-degree column',
    acmc: 'AC and MC',
    se: 'SE, Article 338',
    uf: 'UF, Article 340',
    club: 'a clubhouse',
    a518: 'Article 518',
  },
  codes: (c) => [
    [0, 'ARTICLE 300', 'GENERAL · WIRING METHODS'],
    [c.together, '300.3(B)', 'CONDUCTORS OF THE SAME CIRCUIT'],
    [c.bored, '300.4(A)', 'PROTECTION AGAINST DAMAGE'],
    [c.burial, 'TABLE 300.5', 'MINIMUM COVER REQUIREMENTS'],
    [c.nm, 'ARTICLE 334', 'NONMETALLIC-SHEATHED CABLE'],
    [c.acmc, 'ARTICLE 320 · 330', 'ARMORED + METAL-CLAD CABLE'],
    [c.se, 'ARTICLE 338', 'SERVICE-ENTRANCE CABLE'],
    [c.uf, 'ARTICLE 340', 'UNDERGROUND FEEDER CABLE'],
    [c.a518, 'ARTICLE 518', 'ASSEMBLY OCCUPANCIES'],
  ],
  shots: (c) => [
    { at: 0, x: 1560, y: 1250, zoom: 0.62, sy: 380 },
    { at: c.bored - 0.4, dur: 0.9, x: 1500, y: 1240, zoom: 0.62, sy: 300 },
    { at: c.burial - 0.3, dur: 0.9, x: 2780, y: 1500, zoom: 1.25, sy: 300 },
    { at: c.pick - 0.2, dur: 0.9, x: 1560, y: 1300, zoom: 0.5, sy: 290 },
  ],
  focus: (t, c) => ({
    nm: win(t, c.a300, c.burial) + win(t, c.nm, c.acmc),
    trench: win(t, c.burial, c.pick),
    uf: win(t, c.uf),
    service: win(t, c.se, c.uf),
    se: win(t, c.se, c.uf),
    feeder: win(t, c.burial, c.pick),
  }),
  cards: (c) => [
    { at: c.a300, num: 'ART. 300', title: 'WIRING METHODS', accent: P.cyan, lines: ['300.3(B) ALL CONDUCTORS TOGETHER', '300.4 1¼ IN OR A STEEL PLATE'] },
    { at: c.burial, num: 'T300.5', title: 'MINIMUM COVER', accent: P.yellow, lines: ['DIRECT-BURIAL CABLE · 24 IN', 'PVC 18 IN · RMC 6 IN', '20 A 120 V GFCI DWELLING · 12 IN'] },
    { at: c.nm, num: 'ART. 334', title: 'NM CABLE', accent: P.yellow, lines: ['334.80 FINAL AMPACITY AT 60°C', 'DERATE FROM 90°C, STOP AT 60°C'] },
    { at: c.acmc, num: 'ART. 320 · 330', title: 'AC + MC CABLE', accent: P.silver, lines: ['METAL ARMOR', 'AC: BOND STRIP · MC: GREEN EGC'] },
    { at: c.se, num: 'ART. 338 · 340', title: 'SE + UF CABLE', accent: P.copper, lines: ['SE: SERVICES + FEEDERS', 'UF: WET · DIRECT BURIAL · 60°C'] },
    { at: c.a518, num: 'ART. 518', title: 'ASSEMBLY OCCUPANCIES', accent: P.red, border: 'red', lines: ['100+ PERSONS · NOT A DWELLING', '518.4 LIMITS WIRING METHODS'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    pin(ctx, cam, [1300, 1220], 'HOT · NEUTRAL · EGC TOGETHER', win(t, c.together, c.burial), P.cyan, { dy: -120 });
    const bp = win(t, c.burial, c.pick);
    dim(ctx, cam, [2760, GROUND], [2760, TRENCH_Y], '24 IN', prog(t, c.burial, 0.8) * bp, P.yellow, { dx: 60 });
    pin(ctx, cam, [2860, TRENCH_Y], 'UF · DIRECT BURIAL', bp, P.yellow, { dy: 90 });
    const wp = win(t, c.uf);
    dim(ctx, cam, [WELL.x + 90, GROUND], [WELL.x + 90, TRENCH_Y], '24 IN', prog(t, c.uf, 0.8) * wp, P.yellow, { dx: 60 });
  },
  overlay(ctx, view) {
    studInset(ctx, view);
    cableLineup(ctx, view);
  },
});
