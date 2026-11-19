// The house: one cross-section of a single-family dwelling and its site,
// drawn as a holographic blueprint in world units (1 ft = 28 units). Every
// residential chapter flies its camera around this one set and lights up the
// parts the narration is talking about, so the articles are always seen in
// the place they apply.
//
// Left to right: utility pole, well, grounding electrodes, meter-main, the
// house (mechanical/laundry, kitchen, bath, bedroom, living), A/C condenser,
// a trench to the detached garage, the pool pump and the pool.

import { P, FONT } from '../config.js';
import { clamp, lerp, easeInOutCubic } from '../easing.js';
import { TAU, rgba, glow, neon, tube, label, roundRect, quadPoints, pointAt } from '../gfx.js';

export const FT = 28;
export const GROUND = 1500;
export const CEIL = GROUND - 9 * FT; // 1248
export const TRENCH_Y = 1560; // a little over 24 in of cover
export const HOUSE = { x0: 560, x1: 2620 };
export const PEAK = { x: 1590, y: 930 };
export const ROOMS = [
  { id: 'mech', x0: 560, x1: 960, label: 'MECHANICAL · LAUNDRY' },
  { id: 'kitchen', x0: 960, x1: 1430, label: 'KITCHEN' },
  { id: 'bath', x0: 1430, x1: 1800, label: 'BATH' },
  { id: 'bed', x0: 1800, x1: 2210, label: 'BEDROOM' },
  { id: 'living', x0: 2210, x1: 2620, label: 'LIVING' },
];
export const GARAGE = { x0: 2900, x1: 3330, top: 1220, peak: 1120 };
export const POOL = { x0: 3560, x1: 3960, bottom: 1650 };
export const PANEL = { x: 610, y: 1300, w: 80, h: 130 };
export const SUBPANEL = { x: 2928, y: 1322, w: 52, h: 88 };
export const METER = { x: 470, y: 1300, w: 60, h: 92 };
export const POLE = { x: -60, top: 860 };
export const WELL = { x: 170, bottom: 1860 };
export const RODS = [352, 520];
export const GARAGE_ROD = 2868;
export const WH = { x: 840, y: 1352, w: 80, h: 148 };
export const TUB = { x0: 1450, x1: 1620, rim: 1444 };
export const COUNTER = { x0: 980, x1: 1280, y: 1416 };

// Device locations (world units).
export const DEV = {
  laundry: [722, 1436],
  dryer: [786, 1454],
  sa: [[1012, 1386], [1116, 1386], [1226, 1386]],
  range: [1335, 1474],
  dw: [1080, 1458],
  disposal: [1170, 1468],
  bathRecep: [1752, 1388],
  bedRecep: [[1968, 1470], [2136, 1470]],
  livingRecep: [2400, 1470],
  switch: [2240, 1376],
  outdoor: [2646, 1442],
  acDisc: [2646, 1336],
  garageRecep: [3052, 1440],
  poolRecep: [3346, 1440],
  thermostat: [2560, 1372],
  chime: [2304, 1300],
  fan: [2005, 1248],
  cans: [[1110, 1248], [1250, 1248], [2330, 1248], [2490, 1248]],
  bathLight: [1752, 1300],
  garageLight: [3115, 1222],
  pump: [3430, 1478],
  wellPump: [170, 1826],
  base: [1830, 1950],
};

// Branch circuits and feeders as polylines. `keys` are the focus ids that
// light a circuit up besides its own id.
export const CIRCUITS = [
  { id: 'laundry', color: P.green, w: 2.4, keys: ['laundry', 'mech'], paths: [[[690, 1412], [722, 1412], [722, 1426]]] },
  { id: 'dryer', color: P.copper, w: 3, keys: ['dryer', 'mech'], paths: [[[690, 1422], [786, 1422], [786, 1442]]] },
  { id: 'wh', color: P.copper, w: 3.2, keys: ['wh', 'mech'], paths: [[[690, 1316], [880, 1316], [880, 1352]]] },
  {
    id: 'sa1', color: P.yellow, w: 2.4, keys: ['sa', 'kitchen', 'nm'],
    paths: [[[626, 1300], [626, 1238], [1064, 1238], [1064, 1362], [1012, 1362], [1012, 1376]], [[1064, 1362], [1116, 1362], [1116, 1376]]],
  },
  { id: 'sa2', color: '#FFB020', w: 2.4, keys: ['sa', 'kitchen', 'nm'], paths: [[[632, 1300], [632, 1235], [1226, 1235], [1226, 1376]]] },
  { id: 'range', color: P.copper, w: 3.4, keys: ['range', 'kitchen', 'nm'], paths: [[[638, 1300], [638, 1232], [1335, 1232], [1335, 1462]]] },
  {
    id: 'dw', color: P.cyan, w: 2.2, keys: ['dw', 'kitchen', 'nm'],
    paths: [[[644, 1300], [644, 1229], [1196, 1229], [1196, 1408], [1080, 1408], [1080, 1446]], [[1170, 1408], [1170, 1456]]],
  },
  { id: 'bath', color: P.cyan, w: 2.4, keys: ['bathRecep', 'bath', 'nm'], paths: [[[650, 1300], [650, 1226], [1752, 1226], [1752, 1376]]] },
  {
    id: 'bed', color: P.magenta, w: 2.4, keys: ['bedRecep', 'bed', 'nm'],
    paths: [[[656, 1300], [656, 1223], [2052, 1223], [2052, 1446], [1968, 1446], [1968, 1460]], [[2052, 1446], [2136, 1446], [2136, 1460]]],
  },
  { id: 'base', color: P.red, w: 3, keys: ['base', 'bed', 'nm'], paths: [[[662, 1300], [662, 1220], [1894, 1220], [1894, 1474]]] },
  { id: 'fan', color: '#FF8AF0', w: 2.2, keys: ['fan', 'bed', 'nm'], paths: [[[668, 1300], [668, 1217], [2005, 1217], [2005, 1250]]] },
  {
    id: 'living', color: P.violet, w: 2.4, keys: ['living', 'switch', 'cans', 'livingRecep', 'nm'],
    paths: [
      [[674, 1300], [674, 1214], [2240, 1214], [2240, 1364]],
      [[2240, 1214], [2490, 1214]],
      [[2330, 1214], [2330, 1244]],
      [[2490, 1214], [2490, 1244]],
      [[2400, 1214], [2400, 1460]],
    ],
  },
  { id: 'outdoor', color: P.cyan, w: 2.4, keys: ['outdoor', 'nm'], paths: [[[680, 1300], [680, 1211], [2600, 1211], [2600, 1442], [2634, 1442]]] },
  {
    id: 'ac', color: P.yellow, w: 3, keys: ['ac'],
    paths: [[[686, 1300], [686, 1208], [2606, 1208], [2606, 1336], [2636, 1336]], [[2656, 1350], [2656, 1398], [2706, 1398], [2706, 1414]]],
  },
  {
    id: 'feeder', color: P.yellow, w: 4.6, keys: ['feeder', 'trench', 'subpanel'],
    paths: [[[690, 1344], [702, 1344], [702, 1205], [2594, 1205], [2594, 1492], [2622, TRENCH_Y], [2955, TRENCH_Y], [2955, 1410]]],
  },
  { id: 'well', color: P.copper, w: 3, keys: ['well', 'wellPump', 'uf'], paths: [[[610, 1422], [592, 1422], [592, 1494], [560, TRENCH_Y], [WELL.x, TRENCH_Y], [WELL.x, 1812]]] },
  { id: 'pump', color: P.cyan, w: 2.6, keys: ['pump', 'pool'], paths: [[[2980, 1398], [2994, 1398], [2994, 1575], [3430, 1575], [3430, 1494]]] },
  { id: 'garageRecep', color: P.cyan, w: 2.2, keys: ['garageRecep', 'garage'], paths: [[[2980, 1362], [3052, 1362], [3052, 1428]]] },
  { id: 'poolRecep', color: P.cyan, w: 2.2, keys: ['poolRecep', 'pool'], paths: [[[2980, 1350], [3336, 1350], [3336, 1430]]] },
  {
    id: 'class2', color: P.violet, w: 1.6, dash: [10, 8], keys: ['class2', 'thermostat', 'chime'],
    paths: [[[700, 1300], [700, 1186], [2560, 1186], [2560, 1362]], [[2304, 1186], [2304, 1292]]],
  },
];

export const SERVICE_DROP = quadPoints(-40, 905, 230, 1074, 494, 1010, 26);
export const MAST = [[500, 1004], [500, 1300]];
export const SE_RUN = [[530, 1330], [610, 1330]];
export const GEC = [[[500, 1392], [500, 1540], [520, 1540]], [[520, 1540], [352, 1540]]];
export const WATER_PIPE = [[940, 1780], [940, 1340], [900, 1340], [900, 1352]];
export const WATER_BOND = [[684, 1428], [684, 1484], [940, 1484]];
export const GARAGE_GEC = [[2932, 1404], [2906, 1404], [2906, 1534], [GARAGE_ROD, 1534]];

const GFCI_ROOMS = ['mech', 'kitchen', 'bath', 'garage'];
const AFCI_ROOMS = ['mech', 'kitchen', 'bed', 'living'];

// Screen-size helpers: line widths and text grow gently with zoom instead of
// in proportion, so a wide shot stays legible and a close-up stays crisp.
export const zoomKit = (zoom) => ({
  k: 1 / Math.pow(zoom, 0.65),
  ts: (px) => px / Math.pow(zoom, 0.85),
});

const level = (f, base = 0.42) => lerp(base, 1, clamp(f));

function drawPulses(ctx, paths, color, f, T, k, seed) {
  if (f <= 0.05) return;
  paths.forEach((pts, i) => {
    for (let n = 0; n < 2; n++) {
      const u = easeInOutCubic((T * 0.42 + n * 0.5 + seed * 0.137 + i * 0.21) % 1);
      const [x, y] = pointAt(pts, u);
      glow(ctx, x, y, 22 * k, color, 0.85 * f);
    }
  });
}

function outlineRect(ctx, x, y, w, h, color, width, alpha, fill = null) {
  if (fill) {
    ctx.fillStyle = fill;
    ctx.fillRect(x, y, w, h);
  }
  neon(ctx, [[x, y], [x + w, y], [x + w, y + h], [x, y + h], [x, y]], color, width, { alpha, coreAlpha: 0.35, halo: 0.6 });
}

// Duplex receptacle face (also used for GFCI and in-use covers).
export function receptacle(ctx, x, y, s, color, alpha, o = {}) {
  const w = s;
  const h = s * 1.45;
  ctx.save();
  ctx.globalAlpha *= alpha;
  roundRect(ctx, x - w / 2, y - h / 2, w, h, s * 0.18);
  ctx.fillStyle = 'rgba(8,8,26,0.92)';
  ctx.fill();
  ctx.strokeStyle = color;
  ctx.lineWidth = Math.max(1, s * 0.09);
  ctx.stroke();
  ctx.fillStyle = color;
  if (o.gfci) {
    ctx.fillRect(x - w * 0.28, y - h * 0.06, w * 0.22, h * 0.12);
    ctx.fillRect(x + w * 0.06, y - h * 0.06, w * 0.22, h * 0.12);
  }
  for (const oy of o.gfci ? [-0.3, 0.3] : [-0.22, 0.22]) {
    ctx.fillRect(x - w * 0.22, y + h * oy - h * 0.06, w * 0.08, h * 0.12);
    ctx.fillRect(x + w * 0.14, y + h * oy - h * 0.07, w * 0.08, h * 0.14);
  }
  if (o.cover) {
    ctx.strokeStyle = rgba(P.cyan, 0.9);
    ctx.lineWidth = Math.max(1, s * 0.08);
    roundRect(ctx, x - w * 0.75, y - h * 0.7, w * 1.5, h * 1.4, s * 0.35);
    ctx.stroke();
  }
  ctx.restore();
}

function switchFace(ctx, x, y, s, color, alpha) {
  ctx.save();
  ctx.globalAlpha *= alpha;
  roundRect(ctx, x - s / 2, y - s * 0.72, s, s * 1.44, s * 0.18);
  ctx.fillStyle = 'rgba(8,8,26,0.92)';
  ctx.fill();
  ctx.strokeStyle = color;
  ctx.lineWidth = Math.max(1, s * 0.09);
  ctx.stroke();
  ctx.fillStyle = color;
  ctx.fillRect(x - s * 0.12, y - s * 0.4, s * 0.24, s * 0.5);
  ctx.restore();
}

// Panel interior: main breaker, two columns of branch breakers, neutral bar
// (white, left), equipment ground bar (green, right), main bonding jumper.
function drawPanelInterior(ctx, box, f, o) {
  const { k, ts, main = true, bonded = true, ratings = [] } = o;
  const { x, y, w, h } = box;
  const a = level(f, 0.55);
  ctx.save();
  ctx.globalAlpha *= a;
  roundRect(ctx, x, y, w, h, 4);
  ctx.fillStyle = 'rgba(10,10,30,0.96)';
  ctx.fill();
  ctx.restore();
  neon(ctx, [[x, y], [x + w, y], [x + w, y + h], [x, y + h], [x, y]], P.silver, 2.4 * k, { alpha: a, coreAlpha: 0.5 });
  const inner = { x0: x + w * 0.17, x1: x + w * 0.83 };
  const colW = (inner.x1 - inner.x0) / 2 - 2;
  let rowTop = y + 8;
  if (main) {
    ctx.fillStyle = rgba(P.silver, 0.9 * a);
    ctx.fillRect(x + w * 0.32, y + 7, w * 0.36, h * 0.13);
    label(ctx, '200', x + w / 2, y + 7 + h * 0.1, {
      family: FONT.mono, weight: 800, size: Math.min(h * 0.08, ts(10)), align: 'center', color: '#0A0A1E', alpha: a,
    });
    rowTop = y + 12 + h * 0.15;
  }
  const rows = Math.floor((y + h - 14 - rowTop) / (h * 0.075));
  const pitch = (y + h - 14 - rowTop) / rows;
  for (let r = 0; r < rows; r++) {
    for (let side = 0; side < 2; side++) {
      const bx = side ? inner.x0 + colW + 4 : inner.x0;
      const by = rowTop + r * pitch;
      const rating = ratings[r * 2 + side];
      const hot = rating && rating.f > 0.05;
      ctx.fillStyle = hot ? rgba(rating.color, 0.35 + 0.6 * rating.f) : rgba(P.steel, 0.55 * a);
      ctx.fillRect(bx, by + 1, colW, pitch - 2);
      ctx.fillStyle = rgba('#05050F', 0.9);
      ctx.fillRect(bx + (side ? colW * 0.1 : colW * 0.62), by + pitch * 0.3, colW * 0.28, pitch * 0.4);
      if (rating && rating.text) {
        label(ctx, rating.text, bx + (side ? colW * 0.68 : colW * 0.3), by + pitch * 0.72, {
          family: FONT.mono, weight: 800, size: Math.min(pitch * 0.62, ts(9)), align: 'center',
          color: hot ? '#05050F' : P.white, alpha: Math.max(a, rating.f),
        });
      }
    }
  }
  // Bars.
  const nf = o.neutral ?? 0;
  const gf = o.ground ?? 0;
  ctx.fillStyle = rgba('#F4F6FF', lerp(0.5, 1, nf) * a);
  ctx.fillRect(x + w * 0.05, y + h * 0.28, w * 0.07, h * 0.62);
  ctx.fillStyle = rgba(P.green, lerp(0.5, 1, gf) * a);
  ctx.fillRect(x + w * 0.88, y + h * 0.28, w * 0.07, h * 0.62);
  if (nf > 0.05) glow(ctx, x + w * 0.085, y + h * 0.6, 40 * k, '#FFFFFF', 0.5 * nf);
  if (gf > 0.05) glow(ctx, x + w * 0.915, y + h * 0.6, 40 * k, P.green, 0.5 * gf);
  const mf = o.mbj ?? 0;
  if (bonded) {
    neon(ctx, [[x + w * 0.085, y + h * 0.93], [x + w * 0.915, y + h * 0.93]], P.green, 2.6 * k, { alpha: lerp(0.5, 1, mf) * a });
    if (mf > 0.05) glow(ctx, x + w / 2, y + h * 0.93, 60 * k, P.green, 0.7 * mf);
  }
}

export function drawHouse(ctx, s, cam, focus = {}) {
  const { T } = s;
  const { k, ts } = zoomKit(cam.zoom);
  const F = (id) => clamp(focus[id] ?? 0);
  const any = (...ids) => Math.max(...ids.map(F));
  const roomF = (id) => any(id, 'house', 'rooms');

  // ------------------------------------------------------------- ground
  const soil = ctx.createLinearGradient(0, GROUND, 0, 2100);
  soil.addColorStop(0, 'rgba(22,12,44,0.94)');
  soil.addColorStop(1, 'rgba(4,2,12,0.98)');
  ctx.fillStyle = soil;
  ctx.fillRect(-1400, GROUND, 7000, 2400);
  ctx.save();
  ctx.setLineDash([18 * k, 22 * k]);
  ctx.strokeStyle = 'rgba(138,92,255,0.14)';
  ctx.lineWidth = 1.2 * k;
  for (let y = GROUND + 70; y < 2100; y += 70) {
    ctx.beginPath();
    ctx.moveTo(-1400, y);
    ctx.lineTo(5600, y);
    ctx.stroke();
  }
  ctx.restore();
  neon(ctx, [[-1400, GROUND], [5600, GROUND]], P.violet, 2.2 * k, { alpha: 0.7, coreAlpha: 0.4 });
  const trenchF = any('trench', 'uf');
  if (trenchF > 0.02) {
    ctx.save();
    ctx.globalAlpha = trenchF;
    ctx.fillStyle = 'rgba(0,229,255,0.07)';
    ctx.fillRect(2622, GROUND, 340, TRENCH_Y - GROUND + 26);
    ctx.fillRect(WELL.x - 20, GROUND, 560 - WELL.x + 20, TRENCH_Y - GROUND + 26);
    ctx.restore();
  }

  // --------------------------------------------------- pole, well, drop
  const svc = any('service', 'drop', 'pole');
  tube(ctx, s.chrome, [[POLE.x, POLE.top], [POLE.x, GROUND + 60]], 16 * k, { variant: 'dark', alpha: level(svc, 0.7) });
  tube(ctx, s.chrome, [[POLE.x - 70, POLE.top + 24], [POLE.x + 50, POLE.top + 24]], 9 * k, { variant: 'dark', alpha: level(svc, 0.7) });
  ctx.save();
  ctx.globalAlpha = level(svc, 0.7);
  roundRect(ctx, POLE.x - 56, POLE.top + 44, 34, 58, 8);
  ctx.fillStyle = s.chrome.pattern(ctx, 'dark', 1, 0, 0);
  ctx.fill();
  ctx.restore();
  neon(ctx, SERVICE_DROP, P.silver, 3.2 * k, { alpha: level(any('drop', 'service'), 0.55) });
  drawPulses(ctx, [SERVICE_DROP], P.yellow, any('drop', 'service'), T, k, 1);

  // Well casing with a break mark to show depth.
  const wellF = any('well', 'wellPump', 'uf');
  tube(ctx, s.chrome, [[WELL.x, GROUND - 26], [WELL.x, 1700]], 16 * k, { variant: 'dark', alpha: level(wellF, 0.6), cap: 'butt' });
  tube(ctx, s.chrome, [[WELL.x, 1730], [WELL.x, WELL.bottom]], 16 * k, { variant: 'dark', alpha: level(wellF, 0.6), cap: 'butt' });
  neon(ctx, [[WELL.x - 22, 1708], [WELL.x + 22, 1700]], P.steel, 1.5 * k, { alpha: 0.7, coreAlpha: 0 });
  neon(ctx, [[WELL.x - 22, 1730], [WELL.x + 22, 1722]], P.steel, 1.5 * k, { alpha: 0.7, coreAlpha: 0 });
  ctx.save();
  ctx.globalAlpha = level(wellF, 0.55);
  roundRect(ctx, WELL.x - 10, 1800, 20, 52, 6);
  ctx.fillStyle = s.chrome.pattern(ctx, 'copper', 0.8, 0, 0);
  ctx.fill();
  ctx.restore();
  if (wellF > 0.05) glow(ctx, WELL.x, 1826, 60 * k, P.copper, 0.5 * wellF);

  // Grounding electrodes.
  const rodF = any('rods', 'gec');
  for (const rx of RODS) {
    tube(ctx, s.chrome, [[rx, 1520], [rx, 1520 + 8 * FT]], 7 * k, { variant: 'copper', alpha: level(rodF, 0.6) });
    if (rodF > 0.05) glow(ctx, rx, 1630, 80 * k, P.copper, 0.35 * rodF);
  }
  for (const pts of GEC) neon(ctx, pts, P.green, 2.6 * k, { alpha: level(rodF, 0.45) });
  drawPulses(ctx, GEC, P.green, rodF, T, k, 2);

  // ----------------------------------------------------------- the house
  // Room fills with GFCI / AFCI washes.
  for (const room of ROOMS) {
    const g = ctx.createLinearGradient(0, CEIL, 0, GROUND);
    g.addColorStop(0, 'rgba(24,18,70,0.55)');
    g.addColorStop(1, 'rgba(8,6,26,0.7)');
    ctx.fillStyle = g;
    ctx.fillRect(room.x0, CEIL, room.x1 - room.x0, GROUND - CEIL);
    const rf = roomF(room.id);
    if (rf > 0.02) {
      ctx.fillStyle = rgba(P.cyan, 0.06 * rf);
      ctx.fillRect(room.x0, CEIL, room.x1 - room.x0, GROUND - CEIL);
    }
    if (GFCI_ROOMS.includes(room.id) && F('gfci') > 0.01) {
      ctx.fillStyle = rgba(P.cyan, 0.2 * F('gfci'));
      ctx.fillRect(room.x0, CEIL, room.x1 - room.x0, (GROUND - CEIL) * (AFCI_ROOMS.includes(room.id) && F('afci') > 0.01 ? 0.5 : 1));
    }
    if (AFCI_ROOMS.includes(room.id) && F('afci') > 0.01) {
      const half = GFCI_ROOMS.includes(room.id) && F('gfci') > 0.01;
      const top = half ? CEIL + (GROUND - CEIL) * 0.5 : CEIL;
      ctx.fillStyle = rgba(P.magenta, 0.2 * F('afci'));
      ctx.fillRect(room.x0, top, room.x1 - room.x0, GROUND - top);
    }
  }

  // Blueprint grid on the section, two feet to a square.
  ctx.save();
  ctx.strokeStyle = 'rgba(0,229,255,0.06)';
  ctx.lineWidth = 1 * k;
  ctx.beginPath();
  for (let x = HOUSE.x0 + 2 * FT; x < HOUSE.x1; x += 2 * FT) {
    ctx.moveTo(x, CEIL);
    ctx.lineTo(x, GROUND);
  }
  for (let y = GROUND - 2 * FT; y > CEIL; y -= 2 * FT) {
    ctx.moveTo(HOUSE.x0, y);
    ctx.lineTo(HOUSE.x1, y);
  }
  ctx.stroke();
  ctx.restore();

  // Attic insulation: a soft scalloped band over the ceiling.
  const insF = F('insulation');
  ctx.save();
  ctx.fillStyle = rgba('#FF8FD8', 0.08 + 0.18 * insF);
  ctx.beginPath();
  for (let x = HOUSE.x0 + 30; x < HOUSE.x1 - 10; x += 26) {
    ctx.moveTo(x + 13, CEIL);
    ctx.arc(x, CEIL, 13, 0, Math.PI, true);
  }
  ctx.fill();
  ctx.restore();

  // Shell: slab, walls, ceiling, roof.
  ctx.fillStyle = 'rgba(70,74,110,0.6)';
  ctx.fillRect(HOUSE.x0 - 8, GROUND, HOUSE.x1 - HOUSE.x0 + 16, 16);
  const shellA = level(F('house'), 0.75);
  for (const room of ROOMS.slice(1)) {
    neon(ctx, [[room.x0, CEIL], [room.x0, GROUND]], P.violet, 2 * k, { alpha: 0.55, coreAlpha: 0.25, halo: 0.5 });
  }
  neon(ctx, [[HOUSE.x0, CEIL], [HOUSE.x1, CEIL]], P.violet, 2 * k, { alpha: 0.7, coreAlpha: 0.3, halo: 0.6 });
  tube(ctx, s.chrome, [[HOUSE.x0, GROUND], [HOUSE.x0, CEIL]], 14 * k, { variant: 'chrome', alpha: shellA });
  tube(ctx, s.chrome, [[HOUSE.x1, GROUND], [HOUSE.x1, CEIL]], 14 * k, { variant: 'chrome', alpha: shellA });
  tube(ctx, s.chrome, [[HOUSE.x0 - 40, CEIL + 4], [PEAK.x, PEAK.y], [HOUSE.x1 + 40, CEIL + 4]], 14 * k, {
    variant: 'chrome', alpha: shellA, glowColor: F('house') > 0.05 ? P.cyan : null,
  });

  // Room labels sit under the slab, like a plan legend.
  for (const room of ROOMS) {
    label(ctx, room.label, room.x0 + 12, GROUND + 26 + ts(13), {
      family: FONT.mono, weight: 700, size: ts(13), color: roomF(room.id) > 0.3 ? P.cyan : P.steel,
      alpha: 0.85, spacing: 1.5 / Math.pow(cam.zoom, 0.85),
    });
  }

  // --------------------------------------------------------- circuits
  for (const [i, c] of CIRCUITS.entries()) {
    const f = Math.max(F(c.id), ...c.keys.map(F));
    ctx.save();
    if (c.dash) ctx.setLineDash(c.dash.map((d) => d * k));
    for (const pts of c.paths) {
      neon(ctx, pts, c.color, c.w * k, { alpha: lerp(0.22, 1, f), coreAlpha: 0.3 + 0.5 * f, halo: 0.4 + 0.6 * f });
    }
    ctx.restore();
    drawPulses(ctx, c.paths, c.color, f, T, k, i);
  }

  // ------------------------------------------------------------ service
  const meterF = any('meter', 'service', 'disconnect');
  tube(ctx, s.chrome, MAST, 10 * k, { variant: 'chrome', alpha: level(any('mast', 'service'), 0.65) });
  neon(ctx, quadPoints(494, 1010, 480, 1030, 500, 1020, 6), P.silver, 2 * k, { alpha: 0.6, coreAlpha: 0 });
  ctx.save();
  ctx.globalAlpha = level(any('mast', 'service'), 0.65);
  roundRect(ctx, 486, 990, 28, 18, 6);
  ctx.fillStyle = s.chrome.pattern(ctx, 'dark', 1, 0, 0);
  ctx.fill();
  ctx.restore();
  tube(ctx, s.chrome, SE_RUN, 10 * k, { variant: F('se') > 0.3 ? 'gold' : 'chrome', alpha: level(any('se', 'service'), 0.65), glowColor: F('se') > 0.05 ? P.yellow : null });
  // Meter-main: meter on top, service disconnect breaker below.
  outlineRect(ctx, METER.x, METER.y, METER.w, METER.h, P.silver, 2.4 * k, level(meterF, 0.6), 'rgba(10,10,30,0.95)');
  ctx.save();
  ctx.globalAlpha = level(meterF, 0.6);
  ctx.beginPath();
  ctx.arc(METER.x + METER.w / 2, METER.y + 26, 18, 0, TAU);
  ctx.fillStyle = s.chrome.pattern(ctx, 'cyan', 0.8, 0, 0);
  ctx.fill();
  ctx.restore();
  const discF = F('disconnect');
  ctx.fillStyle = rgba(discF > 0.05 ? P.red : P.steel, lerp(0.6, 1, discF));
  ctx.fillRect(METER.x + 18, METER.y + 56, 24, 22);
  if (discF > 0.05) glow(ctx, METER.x + 30, METER.y + 67, 70 * k, P.red, 0.6 * discF);

  // Main panel.
  drawPanelInterior(ctx, PANEL, any('panel', 'service', 'breakers'), {
    k, ts, neutral: F('neutral'), ground: Math.max(F('groundbar'), F('mbj')), mbj: F('mbj'),
    ratings: focus.ratings || [],
  });
  if (F('panel') > 0.05) glow(ctx, PANEL.x + PANEL.w / 2, PANEL.y + PANEL.h / 2, 160 * k, P.cyan, 0.18 * F('panel'));

  // Water pipe and its bond.
  const waterF = any('waterpipe', 'waterbond');
  tube(ctx, s.chrome, WATER_PIPE, 7 * k, { variant: 'copper', alpha: level(waterF, 0.55) });
  neon(ctx, WATER_BOND, P.green, 2.4 * k, { alpha: level(F('waterbond'), 0.35) });
  drawPulses(ctx, [WATER_BOND], P.green, F('waterbond'), T, k, 3);

  // ---------------------------------------------------------- fixtures
  // Mechanical / laundry.
  const whF = F('wh');
  ctx.save();
  ctx.globalAlpha = level(whF, 0.6);
  roundRect(ctx, WH.x, WH.y, WH.w, WH.h, 18);
  ctx.fillStyle = s.chrome.pattern(ctx, 'chrome', 1.6, WH.x, WH.y);
  ctx.fill();
  ctx.fillStyle = 'rgba(8,6,26,0.45)';
  ctx.fill();
  ctx.restore();
  if (whF > 0.05) glow(ctx, WH.x + WH.w / 2, WH.y + WH.h / 2, 130 * k, P.copper, 0.35 * whF);
  receptacle(ctx, ...DEV.laundry, 14, P.white, level(F('laundry'), 0.6));
  receptacle(ctx, ...DEV.dryer, 18, P.copper, level(F('dryer'), 0.6));

  // Kitchen: base and upper cabinets, counter, sink, dishwasher, range.
  const kf = roomF('kitchen');
  outlineRect(ctx, COUNTER.x0, 1262, COUNTER.x1 - COUNTER.x0, 66, P.steel, 1.6 * k, 0.6, 'rgba(14,12,40,0.8)');
  outlineRect(ctx, COUNTER.x0, COUNTER.y + 8, COUNTER.x1 - COUNTER.x0, GROUND - COUNTER.y - 8, P.steel, 1.6 * k, 0.6, 'rgba(14,12,40,0.8)');
  tube(ctx, s.chrome, [[COUNTER.x0 - 6, COUNTER.y + 4], [COUNTER.x1 + 6, COUNTER.y + 4]], 8 * k, { variant: 'chrome', alpha: level(any('counter', 'sa'), 0.7), cap: 'butt' });
  outlineRect(ctx, 1040, 1424, 80, 74, P.cyan, 1.8 * k, level(F('dw'), 0.5));
  neon(ctx, [[1140, COUNTER.y], [1146, 1440], [1194, 1440], [1200, COUNTER.y]], P.silver, 1.8 * k, { alpha: 0.6, coreAlpha: 0 });
  ctx.fillStyle = rgba(P.silver, level(F('dw'), 0.5));
  ctx.fillRect(DEV.disposal[0] - 10, DEV.disposal[1] - 12, 20, 24);
  const rangeF = F('range');
  outlineRect(ctx, 1290, COUNTER.y, 90, GROUND - COUNTER.y, P.copper, 2 * k, level(rangeF, 0.55), 'rgba(16,10,20,0.85)');
  for (const bx of [1312, 1358]) {
    ctx.fillStyle = rgba(rangeF > 0.3 ? P.red : P.steel, level(rangeF, 0.5));
    ctx.fillRect(bx - 12, COUNTER.y - 4, 24, 4);
  }
  if (rangeF > 0.05) glow(ctx, 1335, 1450, 110 * k, P.copper, 0.35 * rangeF);
  DEV.sa.forEach(([x, y]) => receptacle(ctx, x, y, 14, P.white, level(any('sa', 'counter'), 0.6), { gfci: true }));
  receptacle(ctx, ...DEV.range, 18, P.copper, level(rangeF, 0.5));

  // Bath: tub, vanity, receptacle, vanity light, exhaust fan.
  const bf = roomF('bath');
  ctx.save();
  ctx.globalAlpha = level(any('tub', 'bath'), 0.6);
  roundRect(ctx, TUB.x0, TUB.rim, TUB.x1 - TUB.x0, GROUND - TUB.rim, 22);
  ctx.fillStyle = s.chrome.pattern(ctx, 'chrome', 1.4, TUB.x0, TUB.rim);
  ctx.fill();
  ctx.fillStyle = 'rgba(8,6,26,0.4)';
  ctx.fill();
  ctx.restore();
  outlineRect(ctx, 1720, 1420, 70, 80, P.steel, 1.6 * k, 0.6, 'rgba(14,12,40,0.8)');
  outlineRect(ctx, 1724, 1318, 56, 56, P.silver, 1.4 * k, 0.45);
  receptacle(ctx, ...DEV.bathRecep, 14, P.white, level(any('bathRecep', 'bath'), 0.6), { gfci: true });
  neon(ctx, [[DEV.bathLight[0] - 26, DEV.bathLight[1]], [DEV.bathLight[0] + 26, DEV.bathLight[1]]], P.yellow, 4 * k, { alpha: level(bf, 0.55) });
  outlineRect(ctx, 1646, CEIL, 36, 12, P.silver, 1.4 * k, 0.55);

  // Bedroom: baseboard heater, receptacles, bed, fan.
  const baseF = F('base');
  outlineRect(ctx, DEV.base[0], 1474, DEV.base[1] - DEV.base[0], 22, P.red, 2 * k, level(baseF, 0.55), 'rgba(30,8,18,0.8)');
  if (baseF > 0.05) {
    for (let x = DEV.base[0] + 16; x < DEV.base[1]; x += 18) {
      neon(ctx, [[x, 1470], [x + 4, 1440 - 10 * Math.sin(T * 3 + x)]], P.copper, 1.6 * k, { alpha: 0.6 * baseF, coreAlpha: 0 });
    }
    glow(ctx, (DEV.base[0] + DEV.base[1]) / 2, 1480, 120 * k, P.red, 0.4 * baseF);
  }
  neon(ctx, [[2010, 1500], [2010, 1440], [2196, 1440], [2196, 1500]], P.steel, 1.6 * k, { alpha: 0.4, coreAlpha: 0 });
  neon(ctx, [[2186, 1440], [2186, 1400], [2204, 1400], [2204, 1500]], P.steel, 1.6 * k, { alpha: 0.4, coreAlpha: 0 });
  DEV.bedRecep.forEach(([x, y]) => receptacle(ctx, x, y, 14, P.white, level(any('bedRecep', 'bed'), 0.6)));
  const fanF = any('fan', 'fanbox');
  const [fx, fy] = DEV.fan;
  ctx.fillStyle = rgba(F('fanbox') > 0.05 ? P.green : P.silver, level(fanF, 0.6));
  ctx.fillRect(fx - 12, fy - 6, 24, 8);
  neon(ctx, [[fx, fy + 2], [fx, fy + 36]], P.silver, 2.2 * k, { alpha: level(fanF, 0.6), coreAlpha: 0 });
  const spin = Math.sin(T * 0.9) * 0.5;
  neon(ctx, [[fx - 80 * Math.cos(spin), fy + 40], [fx + 80 * Math.cos(spin), fy + 40]], P.silver, 4 * k, { alpha: level(fanF, 0.6), coreAlpha: 0.3 });
  ctx.fillStyle = rgba(P.silver, level(fanF, 0.6));
  ctx.beginPath();
  ctx.arc(fx, fy + 40, 9, 0, TAU);
  ctx.fill();

  // Living: switch, recessed cans, receptacle, thermostat, chime.
  switchFace(ctx, ...DEV.switch, 14, P.white, level(any('switch', 'living'), 0.6));
  DEV.cans.forEach(([x, y], i) => {
    const cf = any('cans', i < 2 ? 'kitchen' : 'living');
    neon(ctx, [[x - 16, y], [x - 12, y - 18], [x + 12, y - 18], [x + 16, y]], P.silver, 1.8 * k, { alpha: level(cf, 0.55), coreAlpha: 0.2 });
    const cone = ctx.createLinearGradient(0, y, 0, y + 150);
    cone.addColorStop(0, rgba(P.yellow, 0.14 + 0.18 * cf));
    cone.addColorStop(1, rgba(P.yellow, 0));
    ctx.fillStyle = cone;
    ctx.beginPath();
    ctx.moveTo(x - 14, y);
    ctx.lineTo(x + 14, y);
    ctx.lineTo(x + 60, y + 150);
    ctx.lineTo(x - 60, y + 150);
    ctx.closePath();
    ctx.fill();
  });
  receptacle(ctx, ...DEV.livingRecep, 14, P.white, level(any('livingRecep', 'living'), 0.6));
  outlineRect(ctx, DEV.thermostat[0] - 9, DEV.thermostat[1] - 11, 18, 22, P.violet, 1.6 * k, level(any('thermostat', 'class2'), 0.55), 'rgba(10,8,30,0.9)');
  outlineRect(ctx, DEV.chime[0] - 16, DEV.chime[1] - 8, 32, 16, P.violet, 1.6 * k, level(any('chime', 'class2'), 0.55), 'rgba(10,8,30,0.9)');

  // Outside the house: outdoor receptacle, A/C and its disconnect.
  receptacle(ctx, ...DEV.outdoor, 14, P.cyan, level(F('outdoor'), 0.6), { gfci: true, cover: F('outdoor') > 0.3 });
  const acF = F('ac');
  outlineRect(ctx, DEV.acDisc[0] - 10, DEV.acDisc[1] - 14, 20, 28, P.silver, 1.6 * k, level(acF, 0.55), 'rgba(10,10,30,0.95)');
  outlineRect(ctx, 2672, 1414, 108, 86, P.silver, 2 * k, level(acF, 0.55), 'rgba(12,12,34,0.92)');
  ctx.save();
  ctx.globalAlpha = level(acF, 0.55);
  ctx.strokeStyle = P.silver;
  ctx.lineWidth = 1.6 * k;
  ctx.beginPath();
  ctx.arc(2726, 1457, 30, 0, TAU);
  ctx.stroke();
  for (let i = 0; i < 4; i++) {
    const a = Math.sin(T * 1.3) * 2 + (i * TAU) / 4;
    ctx.beginPath();
    ctx.moveTo(2726, 1457);
    ctx.lineTo(2726 + Math.cos(a) * 26, 1457 + Math.sin(a) * 26);
    ctx.stroke();
  }
  ctx.restore();

  // ---------------------------------------------------------- garage
  const gf = any('garage', 'subpanel', 'garageRod', 'garageRecep');
  const gg = ctx.createLinearGradient(0, GARAGE.top, 0, GROUND);
  gg.addColorStop(0, 'rgba(24,18,70,0.5)');
  gg.addColorStop(1, 'rgba(8,6,26,0.7)');
  ctx.fillStyle = gg;
  ctx.fillRect(GARAGE.x0, GARAGE.top, GARAGE.x1 - GARAGE.x0, GROUND - GARAGE.top);
  ctx.fillStyle = 'rgba(70,74,110,0.6)';
  ctx.fillRect(GARAGE.x0 - 8, GROUND, GARAGE.x1 - GARAGE.x0 + 16, 16);
  tube(ctx, s.chrome, [[GARAGE.x0, GROUND], [GARAGE.x0, GARAGE.top]], 12 * k, { variant: 'chrome', alpha: level(gf, 0.7) });
  tube(ctx, s.chrome, [[GARAGE.x1, GROUND], [GARAGE.x1, GARAGE.top]], 12 * k, { variant: 'chrome', alpha: level(gf, 0.7) });
  tube(ctx, s.chrome, [[GARAGE.x0 - 26, GARAGE.top + 4], [(GARAGE.x0 + GARAGE.x1) / 2, GARAGE.peak], [GARAGE.x1 + 26, GARAGE.top + 4]], 12 * k, { variant: 'chrome', alpha: level(gf, 0.7) });
  label(ctx, 'DETACHED GARAGE', GARAGE.x0 + 12, GROUND + 26 + ts(13), {
    family: FONT.mono, weight: 700, size: ts(13), color: gf > 0.3 ? P.cyan : P.steel, alpha: 0.85, spacing: 1.5 / Math.pow(cam.zoom, 0.85),
  });
  drawPanelInterior(ctx, SUBPANEL, any('subpanel', 'garage'), {
    k, ts, main: false, bonded: false, neutral: F('subNeutral'), ground: F('subGround'),
  });
  receptacle(ctx, ...DEV.garageRecep, 14, P.white, level(any('garageRecep', 'garage'), 0.6), { gfci: true });
  neon(ctx, [[DEV.garageLight[0] - 30, DEV.garageLight[1] + 6], [DEV.garageLight[0] + 30, DEV.garageLight[1] + 6]], P.yellow, 4 * k, { alpha: level(gf, 0.5) });
  const grF = F('garageRod');
  tube(ctx, s.chrome, [[GARAGE_ROD, 1520], [GARAGE_ROD, 1520 + 8 * FT]], 7 * k, { variant: 'copper', alpha: level(grF, 0.6) });
  neon(ctx, GARAGE_GEC, P.green, 2.4 * k, { alpha: level(grF, 0.4) });
  drawPulses(ctx, [GARAGE_GEC], P.green, grF, T, k, 4);

  // ------------------------------------------------------------- pool
  const pf = any('pool', 'grid', 'pump');
  const basin = [[POOL.x0, GROUND], [POOL.x0 + 20, POOL.bottom], [POOL.x1 - 20, POOL.bottom], [POOL.x1, GROUND]];
  ctx.save();
  ctx.beginPath();
  ctx.moveTo(POOL.x0, GROUND - 4);
  for (let x = POOL.x0; x <= POOL.x1; x += 16) ctx.lineTo(x, GROUND - 6 + Math.sin(x * 0.04 + T * 2.2) * 3);
  ctx.lineTo(POOL.x1 - 20, POOL.bottom);
  ctx.lineTo(POOL.x0 + 20, POOL.bottom);
  ctx.closePath();
  const water = ctx.createLinearGradient(0, GROUND, 0, POOL.bottom);
  water.addColorStop(0, rgba(P.cyan, 0.4 + 0.2 * pf));
  water.addColorStop(1, rgba('#102A8A', 0.6));
  ctx.fillStyle = water;
  ctx.fill();
  ctx.restore();
  tube(ctx, s.chrome, basin, 10 * k, { variant: 'chrome', alpha: level(pf, 0.7) });
  ctx.save();
  ctx.globalAlpha = level(any('pump', 'pool'), 0.6);
  roundRect(ctx, DEV.pump[0] - 26, DEV.pump[1] - 16, 52, 38, 10);
  ctx.fillStyle = s.chrome.pattern(ctx, 'cyan', 0.9, 0, 0);
  ctx.fill();
  ctx.restore();
  neon(ctx, [[DEV.pump[0] + 26, 1490], [POOL.x0 + 14, 1600]], P.silver, 3 * k, { alpha: 0.45, coreAlpha: 0 });
  receptacle(ctx, ...DEV.poolRecep, 14, P.cyan, level(F('poolRecep'), 0.55), { gfci: true });
  label(ctx, 'POOL', (POOL.x0 + POOL.x1) / 2, POOL.bottom - 20, {
    family: FONT.mono, weight: 700, size: ts(13), align: 'center', color: pf > 0.3 ? P.cyan : P.steel, alpha: 0.85,
  });

  // Faint labels for the site features.
  const tag = (text, x, y, f, align = 'center') =>
    label(ctx, text, x, y, { family: FONT.mono, weight: 700, size: ts(12), align, color: P.steel, alpha: 0.35 + 0.6 * f });
  tag('UTILITY', POLE.x, POLE.top - 14, svc);
  tag('WELL', WELL.x, GROUND - 40, wellF);
  tag('METER-MAIN', METER.x - 8, METER.y + 30, meterF, 'right');
  tag('A/C', 2726, 1404, acF);
}
