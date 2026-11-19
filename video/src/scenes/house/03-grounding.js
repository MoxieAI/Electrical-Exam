// Residential map 3/9 — grounding and bonding: Article 250 (with 200).
// Electrodes, the electrode conductor, the water-pipe bond, the main bonding
// jumper, separation downstream, and a ground fault traced all the way from
// a garage receptacle back to the utility transformer.

import { P } from '../../config.js';
import { prog, tween, easeOutCubic } from '../../easing.js';
import { glow } from '../../gfx.js';
import { chapter, win, dim, pin, cross, trace } from '../../house/chapter.js';
import { RODS, FT, PANEL, SUBPANEL, DEV, TRENCH_Y, SERVICE_DROP, POLE, zoomKit } from '../../house/world.js';

// Fault current: garage receptacle box -> equipment grounding conductor ->
// subpanel ground bar -> feeder EGC -> main ground bar -> main bonding jumper
// -> neutral -> service conductors -> transformer.
const FAULT_PATH = [
  [DEV.garageRecep[0], DEV.garageRecep[1]],
  [3052, 1362], [2980, 1362], [SUBPANEL.x + SUBPANEL.w * 0.915, 1380],
  [2955, 1410], [2955, TRENCH_Y], [2622, TRENCH_Y], [2594, 1492], [2594, 1205], [702, 1205], [702, 1344],
  [PANEL.x + PANEL.w * 0.915, 1380], [PANEL.x + PANEL.w * 0.915, 1421], [PANEL.x + PANEL.w * 0.085, 1421],
  [PANEL.x + PANEL.w * 0.085, 1340], [610, 1330], [530, 1330], [500, 1330], [500, 1004],
  ...[...SERVICE_DROP].reverse(),
  [POLE.x - 39, POLE.top + 70],
];

export default chapter({
  id: 'grounding',
  part: 3,
  name: 'GROUNDING & BONDING',
  title: 'GROUNDING & BONDING',
  kicker: 'ART. 250 · 200',
  glow: P.green,
  transcript:
    'Article 250 is the safety net under all of it. Two ground rods, at least six feet apart, ' +
    'tied in with a grounding electrode conductor. The metal water pipe gets bonded too. ' +
    'The main bonding jumper joins neutral and ground at the service, and only there. ' +
    'Downstream they stay separate, or the ground wire carries current it was never meant to. ' +
    'Then, when a hot conductor faults to a metal box, the equipment ground carries that current ' +
    'straight back to the source, and the breaker trips.',
  cues: {
    a250: 'Article 250',
    rods: 'Two ground rods',
    six: 'six feet apart',
    gec: 'grounding electrode conductor',
    water: 'metal water pipe',
    mbj: 'main bonding jumper',
    only: 'only there',
    down: 'Downstream',
    never: 'never meant to',
    fault: 'faults to a metal box',
    egc: 'the equipment ground',
    source: 'back to the source',
    trips: 'the breaker trips',
  },
  codes: (c) => [
    [0, 'ARTICLE 250', 'GROUNDING + BONDING'],
    [c.rods, '250.53', 'GROUNDING ELECTRODES'],
    [c.gec, 'TABLE 250.66', 'ELECTRODE CONDUCTOR SIZE'],
    [c.water, '250.104(A)', 'METAL WATER PIPING'],
    [c.mbj, '250.24(B)', 'MAIN BONDING JUMPER'],
    [c.down, '250.142(B)', 'LOAD SIDE OF THE SERVICE'],
    [c.fault, '250.4(A)(5)', 'EFFECTIVE FAULT-CURRENT PATH'],
  ],
  shots: (c) => [
    { at: 0, x: 470, y: 1480, zoom: 1.0 },
    { at: c.water - 0.25, dur: 0.8, x: 800, y: 1440, zoom: 1.35 },
    { at: c.mbj - 0.2, dur: 0.8, x: 650, y: 1380, zoom: 2.7 },
    { at: c.down - 0.25, dur: 1.0, x: 2960, y: 1400, zoom: 1.7 },
    { at: c.fault - 0.45, dur: 1.2, x: 1500, y: 1300, zoom: 0.4 },
    { at: c.trips - 0.2, dur: 0.8, x: 2980, y: 1400, zoom: 1.35 },
  ],
  focus: (t, c) => ({
    rods: win(t, c.rods, c.water),
    gec: win(t, c.gec, c.water),
    waterbond: win(t, c.water, c.mbj),
    waterpipe: win(t, c.water, c.mbj),
    mbj: win(t, c.mbj, c.down),
    neutral: win(t, c.mbj, c.down),
    panel: win(t, c.mbj - 0.2, c.down),
    subpanel: win(t, c.down - 0.2, c.fault),
    subNeutral: win(t, c.down, c.fault),
    subGround: win(t, c.down, c.fault),
    garageRecep: win(t, c.fault - 0.2),
  }),
  cards: (c) => [
    { at: c.a250, num: 'ART. 250', title: 'GROUNDING + BONDING', accent: P.green, lines: ['AN EFFECTIVE GROUND-FAULT', 'CURRENT PATH · 250.4(A)(5)'] },
    { at: c.rods, num: '250.52 · 250.53', title: 'GROUNDING ELECTRODES', accent: P.copper, lines: ['8 FT RODS · ≥ 6 FT APART', '250.53(A)(2) SUPPLEMENTAL ROD'] },
    { at: c.gec, num: 'T250.66', title: 'ELECTRODE CONDUCTOR', accent: P.green, lines: ['2/0 Cu SERVICE → #4 Cu GEC', 'RODS ONLY → #6 Cu · 250.66(A)'] },
    { at: c.water, num: '250.104(A)', title: 'METAL WATER PIPING', accent: P.copper, lines: ['BONDED TO THE SERVICE'] },
    { at: c.mbj, num: '250.24(B)', title: 'MAIN BONDING JUMPER', accent: P.green, lines: ['NEUTRAL + GROUND JOINED', 'AT THE SERVICE ONLY'] },
    { at: c.down, num: '250.142(B)', title: 'DOWNSTREAM', accent: P.red, border: 'red', lines: ['NO NEUTRAL–GROUND BOND', 'AT A SUBPANEL'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    const { k } = zoomKit(cam.zoom);
    dim(ctx, cam, [RODS[1] + 26, 1520], [RODS[1] + 26, 1520 + 8 * FT], '8 FT', win(t, c.rods + 0.2, c.water), P.copper, { dx: 34 });
    dim(ctx, cam, [RODS[0], 1772], [RODS[1], 1772], '≥ 6 FT', win(t, c.six, c.water), P.copper, { dy: 22 });
    pin(ctx, cam, [500, 1460], 'GEC', win(t, c.gec, c.water), P.green, { dx: -90, dy: -30, align: 'right' });
    pin(ctx, cam, [940, 1484], 'WATER PIPE BOND', win(t, c.water + 0.2, c.mbj), P.green, { dx: 60, dy: -90 });
    pin(ctx, cam, [PANEL.x + PANEL.w / 2, PANEL.y + PANEL.h * 0.93], 'MAIN BONDING JUMPER', win(t, c.mbj + 0.2, c.down), P.green, { dy: 60 });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.085, PANEL.y + PANEL.h * 0.45], 'N', win(t, c.only, c.down), P.white, { dx: -60, dy: -20 });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.915, PANEL.y + PANEL.h * 0.45], 'G', win(t, c.only, c.down), P.green, { dx: 60, dy: -20 });
    // Subpanel: bars stay apart.
    const sp = win(t, c.down, c.fault);
    cross(ctx, cam, [SUBPANEL.x + SUBPANEL.w / 2, SUBPANEL.y + SUBPANEL.h * 0.93], 26, prog(t, c.down + 0.3, 0.6) * sp);
    pin(ctx, cam, [SUBPANEL.x + SUBPANEL.w * 0.085, SUBPANEL.y + SUBPANEL.h * 0.5], 'NEUTRAL · ISOLATED', sp, P.white, { dx: -40, dy: -110, align: 'right' });
    pin(ctx, cam, [SUBPANEL.x + SUBPANEL.w * 0.915, SUBPANEL.y + SUBPANEL.h * 0.5], 'GROUND · BONDED', sp, P.green, { dx: 60, dy: -60, align: 'left' });
    // The fault.
    const age = t - c.fault;
    if (age > 0) {
      const [fx, fy] = DEV.garageRecep;
      const flash = 1 - easeOutCubic(prog(age, 0, 0.6));
      glow(ctx, fx, fy, 120 * k, P.yellow, 0.9 * flash + 0.2);
      trace(ctx, cam, FAULT_PATH, tween(t, c.egc - 0.1, Math.max(0.8, c.source - c.egc + 0.9)), P.red, 5);
      pin(ctx, cam, [fx, fy], 'HOT TO METAL BOX', win(t, c.fault, c.egc + 0.4), P.yellow, { dy: -110 });
    }
    const trip = t - c.trips;
    if (trip > 0) {
      const cx = SUBPANEL.x + SUBPANEL.w * 0.5;
      const cy = SUBPANEL.y + SUBPANEL.h * 0.4;
      glow(ctx, cx, cy, 160 * k, '#FFFFFF', 0.9 * (1 - easeOutCubic(prog(trip, 0, 0.7))));
      pin(ctx, cam, [cx, cy], 'BREAKER TRIPS', win(t, c.trips + 0.1), P.red, { dx: 0, dy: -140 });
    }
  },
});
