// Residential map 6/9 — boxes, devices and luminaires: Articles 314, 404,
// 406 and 410. A box-fill count, the fan box, the switch neutral, TR and WR
// receptacles, the bathtub zone and recessed-luminaire clearance.
//
// Box fill (Table 314.16(B), #14 AWG = 2.0 in³): two 14/2 NM cables into an
// 18.0 in³ device box with one receptacle:
//   4 insulated conductors × 1 ... 4
//   all equipment grounds ........ 1
//   device yoke .................. 2
//   7 × 2.0 in³ = 14.0 in³ ≤ 18.0 in³

import { P, FONT } from '../../config.js';
import { clamp, prog, tween, easeOutCubic } from '../../easing.js';
import { glass, label, neon, glow, roundRect, verdict } from '../../gfx.js';
import { chapter, win, dim, pin, cross, zone } from '../../house/chapter.js';
import { DEV, TUB, CEIL, FT } from '../../house/world.js';

const BOX = { x: 40, y: 560, w: 700, h: 372 };

function boxFill(ctx, view) {
  const { t, c, chrome } = view;
  const appear = win(t, c.a314 - 0.2, c.fan - 0.15);
  if (appear <= 0) return;
  ctx.save();
  ctx.globalAlpha = appear;
  glass(ctx, chrome, BOX.x, BOX.y, BOX.w, BOX.h, { r: 16, border: 'cyan', borderWidth: 1.8, fill: 'rgba(4,8,24,0.92)', glowColor: P.cyan, glowAlpha: 0.1 });
  label(ctx, '314.16 · BOX FILL · 18.0 in³ BOX', BOX.x + 24, BOX.y + 38, { family: FONT.mono, weight: 800, size: 18, color: P.cyan, spacing: 2 });

  // The box, two cables, the device.
  const bx = BOX.x + 70;
  const by = BOX.y + 70;
  roundRect(ctx, bx, by, 190, 270, 12);
  ctx.fillStyle = 'rgba(14,12,40,0.95)';
  ctx.fill();
  ctx.strokeStyle = chrome.pattern(ctx, 'chrome', 1.2, 0, 0);
  ctx.lineWidth = 6;
  ctx.stroke();
  const countAt = (i) => c.count + i * 0.28;
  const wires = [
    { pts: [[bx + 60, by - 30], [bx + 60, by + 70], [bx + 80, by + 110]], color: '#2A2A36', glowC: P.yellow, n: 0 },
    { pts: [[bx + 90, by - 30], [bx + 90, by + 60], [bx + 120, by + 110]], color: '#F2F2F2', glowC: P.yellow, n: 1 },
    { pts: [[bx + 60, by + 300], [bx + 60, by + 200], [bx + 80, by + 160]], color: '#2A2A36', glowC: P.yellow, n: 2 },
    { pts: [[bx + 90, by + 300], [bx + 90, by + 210], [bx + 120, by + 160]], color: '#F2F2F2', glowC: P.yellow, n: 3 },
  ];
  for (const w of wires) {
    const lit = win(t, countAt(w.n), c.grounds + 0.2);
    neon(ctx, w.pts, lit > 0.1 ? P.yellow : w.color, 5, { coreAlpha: 0.5, halo: lit });
    neon(ctx, w.pts, w.color, 3, { coreAlpha: 0, halo: 0 });
  }
  const g = win(t, c.grounds, c.yoke + 0.2);
  neon(ctx, [[bx + 140, by - 30], [bx + 150, by + 60], [bx + 160, by + 130]], g > 0.1 ? P.green : '#D97736', 3, { coreAlpha: 0.3, halo: g });
  neon(ctx, [[bx + 140, by + 300], [bx + 150, by + 210], [bx + 160, by + 140]], g > 0.1 ? P.green : '#D97736', 3, { coreAlpha: 0.3, halo: g });
  // Device yoke.
  const y2 = win(t, c.yoke, c.fan);
  roundRect(ctx, bx + 70, by + 95, 70, 80, 8);
  ctx.fillStyle = y2 > 0.1 ? 'rgba(0,229,255,0.35)' : 'rgba(200,206,230,0.25)';
  ctx.fill();
  ctx.strokeStyle = y2 > 0.1 ? P.cyan : P.silver;
  ctx.lineWidth = 2.5;
  ctx.stroke();
  if (y2 > 0.1) glow(ctx, bx + 105, by + 135, 90, P.cyan, 0.4 * y2);

  // The tally.
  const tx = BOX.x + 330;
  const rows = [
    [c.count, 'CONDUCTORS', `${Math.min(4, Math.max(0, Math.floor((t - c.count) / 0.28) + 1))} × 1`, P.yellow],
    [c.grounds, 'ALL EGCs', '1', P.green],
    [c.yoke, 'DEVICE YOKE', '2', P.cyan],
    [c.yoke + 0.7, '7 × 2.0 in³', '14.0 in³', P.white],
  ];
  rows.forEach(([at, l, r, color], i) => {
    const p = tween(t, at, 0.4, easeOutCubic);
    if (p <= 0) return;
    const ry = BOX.y + 110 + i * 52;
    label(ctx, l, tx, ry, { family: FONT.mono, weight: 700, size: 18, color: P.silver, alpha: p, spacing: 1 });
    label(ctx, r, BOX.x + BOX.w - 30, ry, { family: FONT.mono, weight: 800, size: 22, align: 'right', color, alpha: p, glowColor: color, glowBlur: 10 });
  });
  const okP = prog(t, c.yoke + 1.0, 0.5);
  if (okP > 0) {
    label(ctx, '≤ 18.0 in³', tx, BOX.y + 330, { family: FONT.mono, weight: 800, size: 24, color: P.green, alpha: clamp(okP * 2), glowColor: P.green });
    verdict(ctx, BOX.x + BOX.w - 60, BOX.y + 322, 52, t - (c.yoke + 1.0), true);
  }
  ctx.restore();
}

export default chapter({
  id: 'devices',
  part: 6,
  name: 'BOXES, DEVICES & LIGHTING',
  title: 'BOXES & DEVICES',
  kicker: 'ART. 314 · 404 · 406 · 410',
  glow: P.cyan,
  transcript:
    'Every splice lands in a box sized by Article 314: count each conductor, all the grounds as one, the device yoke as two. ' +
    'A ceiling fan hangs only from a box listed to carry it. ' +
    'Article 404 wants a neutral at switch locations, ready for smart controls. ' +
    'Article 406 calls for tamper-resistant receptacles throughout the home, and weather-resistant ones with in-use covers outside. ' +
    "Article 410 keeps hanging fixtures out of the tub zone, three feet out and eight feet up, and keeps recessed cans off the insulation unless they're IC rated.",
  cues: {
    a314: 'Article 314',
    count: 'count each conductor',
    grounds: 'all the grounds as one',
    yoke: 'the device yoke as two',
    fan: 'A ceiling fan',
    a404: 'Article 404',
    neutral: 'a neutral at switch',
    a406: 'Article 406',
    tr: 'tamper-resistant',
    wr: 'weather-resistant',
    a410: 'Article 410',
    tub: 'out of the tub zone',
    recessed: 'recessed cans',
  },
  codes: (c) => [
    [0, 'ARTICLE 314', 'BOXES + CONDUIT BODIES'],
    [c.count, 'TABLE 314.16(B)', 'VOLUME PER CONDUCTOR'],
    [c.fan, '314.27(C)', 'BOXES FOR CEILING FANS'],
    [c.a404, 'ARTICLE 404', 'SWITCHES'],
    [c.a406, 'ARTICLE 406', 'RECEPTACLES'],
    [c.a410, 'ARTICLE 410', 'LUMINAIRES'],
    [c.recessed, '410.116', 'RECESSED · CLEARANCE'],
  ],
  shots: (c) => [
    { at: 0, x: 2360, y: 1360, zoom: 1.35, sy: 300 },
    { at: c.fan - 0.25, dur: 0.8, x: 2005, y: 1300, zoom: 2.2 },
    { at: c.a404 - 0.25, dur: 0.8, x: 2240, y: 1372, zoom: 2.6 },
    { at: c.a406 - 0.25, dur: 0.8, x: 2400, y: 1440, zoom: 2.4 },
    { at: c.wr - 0.25, dur: 0.7, x: 2650, y: 1420, zoom: 2.3 },
    { at: c.a410 - 0.25, dur: 0.9, x: 1590, y: 1350, zoom: 1.2 },
    { at: c.recessed - 0.2, dur: 0.8, x: 2410, y: 1270, zoom: 2.0 },
  ],
  focus: (t, c) => ({
    switch: win(t, c.a404 - 0.2, c.a406),
    livingRecep: win(t, c.a314, c.fan) + win(t, c.tr, c.wr),
    fan: win(t, c.fan, c.a404),
    fanbox: win(t, c.fan, c.a404),
    outdoor: win(t, c.wr, c.a410),
    tub: win(t, c.a410, c.recessed),
    bath: win(t, c.a410, c.recessed),
    cans: win(t, c.recessed),
    insulation: win(t, c.recessed),
  }),
  cards: (c) => [
    { at: c.a314, num: '314.16', title: 'BOX FILL', accent: P.cyan, lines: ['T314.16(B) #14 = 2.0 in³', '#12 = 2.25 · #10 = 2.5'] },
    { at: c.fan, num: '314.27(C)', title: 'CEILING FAN BOX', accent: P.green, lines: ['LISTED FOR FAN SUPPORT', 'UP TO 70 LB'] },
    { at: c.a404, num: 'ART. 404', title: 'SWITCHES', accent: P.white, lines: ['404.2(C) NEUTRAL AT SWITCH', 'LOCATIONS FOR LIGHTING'] },
    { at: c.a406, num: 'ART. 406', title: 'RECEPTACLES', accent: P.cyan, lines: ['406.12 TAMPER-RESISTANT', '406.9 WR + IN-USE COVER OUTSIDE'] },
    { at: c.a410, num: 'ART. 410', title: 'LUMINAIRES', accent: P.yellow, lines: ['410.10(D) TUB ZONE 3 FT · 8 FT', '410.116 NON-IC: 3 IN CLEARANCE'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    pin(ctx, cam, [DEV.fan[0], DEV.fan[1] - 2], 'LISTED FAN BOX', win(t, c.fan + 0.1, c.a404), P.green, { dx: 120, dy: -40, align: 'left' });
    pin(ctx, cam, DEV.switch, 'NEUTRAL IN THE BOX', win(t, c.neutral, c.a406), P.white, { dx: -40, dy: -70, align: 'right' });
    pin(ctx, cam, DEV.livingRecep, 'TR · SHUTTERED', win(t, c.tr, c.wr), P.cyan, { dy: -70 });
    pin(ctx, cam, DEV.outdoor, 'WR + IN-USE COVER', win(t, c.wr + 0.1, c.a410), P.cyan, { dx: 40, dy: -70, align: 'left' });
    // 410.10(D): the bathtub zone.
    const zp = win(t, c.a410, c.recessed);
    zone(ctx, cam, 1430, CEIL, TUB.x1 + 3 * FT, TUB.rim, P.cyan, prog(t, c.tub - 0.3, 0.8) * zp);
    dim(ctx, cam, [TUB.x1, TUB.rim - 12], [TUB.x1 + 3 * FT, TUB.rim - 12], '3 FT', prog(t, c.tub, 0.7) * zp, P.cyan, { dy: -20 });
    dim(ctx, cam, [TUB.x1 + 3 * FT + 14, TUB.rim], [TUB.x1 + 3 * FT + 14, CEIL], '8 FT ↑', prog(t, c.tub + 0.2, 0.7) * zp, P.cyan, { dx: 46 });
    const ghost = prog(t, c.tub + 0.4, 0.5) * zp;
    if (ghost > 0) {
      neon(ctx, [[1540, CEIL], [1540, 1320]], P.silver, 2, { alpha: ghost, coreAlpha: 0 });
      neon(ctx, [[1520, 1320], [1560, 1320], [1550, 1340], [1530, 1340], [1520, 1320]], P.silver, 2, { alpha: ghost, coreAlpha: 0 });
      cross(ctx, cam, [1540, 1310], 70, prog(t, c.tub + 0.7, 0.5) * zp);
    }
    // 410.116: insulation clearance unless the can is IC rated.
    const rp = win(t, c.recessed);
    const [ic, nonIc] = [DEV.cans[2], DEV.cans[3]];
    pin(ctx, cam, [ic[0], ic[1] - 18], 'IC RATED · CONTACT OK', rp, P.green, { dy: -90 });
    zone(ctx, cam, nonIc[0] - 16 - 7, CEIL - 30, nonIc[0] + 16 + 7, CEIL, P.yellow, prog(t, c.recessed + 0.3, 0.6) * rp);
    pin(ctx, cam, [nonIc[0], nonIc[1] - 30], 'NON-IC · 3 IN CLEAR', rp, P.yellow, { dx: 40, dy: -80 });
  },
  overlay(ctx, view) {
    boxFill(ctx, view);
  },
});
