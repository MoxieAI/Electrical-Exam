// Residential map 8/9 — beyond the walls: Article 225 (with 250.32), Chapter 9
// Table 8, Article 680 and Article 725.
//
// Voltage drop, 50 A feeder to the detached garage on #6 Cu, 150 ft, 40 A load:
//   Table 8: #6 Cu, stranded, uncoated = 0.491 Ω/kFT (26,240 cmil)
//   VD = 2 × 150 × 0.491 × 40 / 1,000 = 5.9 V → 5.9 / 240 = 2.5%
//   (215.2 informational note: 3% feeder, 5% feeder + branch)

import { P } from '../../config.js';
import { prog } from '../../easing.js';
import { neon } from '../../gfx.js';
import { chapter, win, dim, pin } from '../../house/chapter.js';
import { SUBPANEL, GARAGE_ROD, POOL, GROUND, TRENCH_Y, FT, DEV, zoomKit } from '../../house/world.js';

export default chapter({
  id: 'beyond-walls',
  part: 8,
  name: 'BEYOND THE WALLS',
  title: 'BEYOND THE WALLS',
  kicker: 'ART. 225 · CH. 9 T8 · 680 · 725',
  glow: P.cyan,
  nebula: 'tide',
  transcript:
    'Outside, Article 225 takes a feeder to the detached garage: a disconnect at the garage, its own ground rod, ' +
    'and four wires, with neutral and ground kept apart. ' +
    'Chapter 9, Table 8 gives the resistance to check voltage drop. ' +
    'A hundred fifty feet of six copper at forty amps loses about two and a half percent. ' +
    'Article 680 wraps the pool in an equipotential bonding grid of eight-gauge solid copper and puts GFCI on the pump. ' +
    'And Article 725 keeps the thermostat and doorbell wiring separated from the power conductors.',
  cues: {
    a225: 'Article 225',
    garage: 'detached garage',
    disc: 'a disconnect at the garage',
    rod: 'its own ground rod',
    four: 'four wires',
    t8: 'Chapter 9, Table 8',
    vd: 'voltage drop',
    feet: 'A hundred fifty feet',
    loses: 'about two and a half',
    a680: 'Article 680',
    grid: 'equipotential bonding grid',
    pump: 'GFCI on the pump',
    a725: 'Article 725',
    thermo: 'thermostat and doorbell',
  },
  codes: (c) => [
    [0, 'ARTICLE 225', 'OUTSIDE BRANCH CIRCUITS + FEEDERS'],
    [c.rod, '250.32', 'BUILDINGS SUPPLIED BY A FEEDER'],
    [c.t8, 'CHAPTER 9 · T8', 'CONDUCTOR PROPERTIES'],
    [c.a680, 'ARTICLE 680', 'SWIMMING POOLS'],
    [c.grid, '680.26', 'EQUIPOTENTIAL BONDING'],
    [c.a725, 'ARTICLE 725', 'CLASS 2 + CLASS 3 CIRCUITS'],
  ],
  shots: (c) => [
    { at: 0, x: 2780, y: 1420, zoom: 0.95 },
    { at: c.disc - 0.25, dur: 0.8, x: 2930, y: 1430, zoom: 1.6 },
    { at: c.four - 0.25, dur: 0.8, x: 2780, y: 1545, zoom: 2.3 },
    { at: c.t8 - 0.25, dur: 0.9, x: 2600, y: 1420, zoom: 0.75, sy: 340 },
    { at: c.a680 - 0.25, dur: 1.0, x: 3640, y: 1520, zoom: 1.1 },
    { at: c.a725 - 0.25, dur: 1.0, x: 2430, y: 1300, zoom: 1.4 },
  ],
  focus: (t, c) => ({
    feeder: win(t, 0, c.a680),
    trench: win(t, c.four - 0.2, c.t8 + 0.5),
    garage: win(t, c.garage, c.a680),
    subpanel: win(t, c.disc, c.a680),
    subNeutral: win(t, c.four, c.t8),
    subGround: win(t, c.four, c.t8),
    garageRod: win(t, c.rod, c.t8),
    pool: win(t, c.a680, c.a725),
    grid: win(t, c.grid, c.a725),
    pump: win(t, c.pump, c.a725),
    poolRecep: win(t, c.pump, c.a725),
    class2: win(t, c.a725),
  }),
  sheets: (c) => [
    {
      x: 40, y: 600, w: 900, at: c.t8 - 0.1, until: c.a680 - 0.2, title: 'CHAPTER 9 · TABLE 8 · VOLTAGE DROP',
      rows: [
        { at: c.t8 + 0.4, l: '#6 Cu · 26,240 cmil · 0.491 Ω PER 1,000 FT', r: '' },
        { at: c.feet, l: 'VD = 2 × 150 FT × 0.491 Ω × 40 A ÷ 1,000', r: '5.9 V' },
        { at: c.loses, l: '5.9 V ÷ 240 V', r: '2.5%', strong: true, rule: true },
        { at: c.loses + 0.6, l: '215.2 INFO NOTE: 3% FEEDER · 5% TOTAL', r: '', color: P.green },
      ],
    },
  ],
  cards: (c) => [
    { at: c.a225, num: 'ART. 225', title: 'OUTSIDE FEEDERS', accent: P.yellow, lines: ['225.31 DISCONNECT AT THE BUILDING', '225.30 ONE SUPPLY PER BUILDING'] },
    { at: c.rod, num: '250.32', title: 'SEPARATE BUILDING', accent: P.green, lines: ['ITS OWN GROUNDING ELECTRODE', '4-WIRE · NO NEUTRAL–GROUND BOND'] },
    { at: c.t8, num: 'CH. 9 T8', title: 'CONDUCTOR PROPERTIES', accent: P.cyan, lines: ['AREA · STRANDING · RESISTANCE', '#6 Cu: 0.491 Ω PER 1,000 FT'] },
    { at: c.a680, num: 'ART. 680', title: 'SWIMMING POOLS', accent: P.cyan, lines: ['680.26 #8 SOLID Cu BONDING', '680.21 GFCI ON THE PUMP MOTOR', '680.22 RECEPTACLE ≥ 6 FT AWAY'] },
    { at: c.a725, num: 'ART. 725', title: 'CLASS 2 CIRCUITS', accent: P.violet, lines: ['THERMOSTAT · DOORBELL', 'SEPARATED FROM POWER WIRING'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    const { k } = zoomKit(cam.zoom);
    pin(ctx, cam, [SUBPANEL.x + SUBPANEL.w / 2, SUBPANEL.y], 'DISCONNECT AT THE GARAGE', win(t, c.disc, c.four), P.yellow, { dy: -110 });
    dim(ctx, cam, [GARAGE_ROD - 30, 1520], [GARAGE_ROD - 30, 1520 + 8 * FT], '8 FT ROD', win(t, c.rod, c.t8), P.copper, { dx: -60 });
    // The feeder opens into its four conductors in the trench.
    const fp = win(t, c.four - 0.1, c.t8 + 0.3);
    if (fp > 0) {
      const wires = [[-15, '#3A3A4A'], [-5, P.red], [5, '#F4F6FF'], [15, P.green]];
      for (const [dy, color] of wires) {
        neon(ctx, [[2640, TRENCH_Y + dy * k], [2940, TRENCH_Y + dy * k]], color, 3 * k, { alpha: fp, coreAlpha: 0.5 });
      }
      pin(ctx, cam, [2780, TRENCH_Y + 15 * k], '2 HOTS · NEUTRAL · EGC', fp, P.yellow, { dy: 80 });
    }
    dim(ctx, cam, [2622, TRENCH_Y - 40], [2955, TRENCH_Y - 40], '150 FT RUN', win(t, c.feet, c.a680), P.cyan, { dy: -20 });
    // Pool: equipotential bonding around the perimeter and the shell.
    const gp = win(t, c.grid, c.a725);
    if (gp > 0) {
      ctx.save();
      ctx.setLineDash([12 * k, 9 * k]);
      neon(ctx, [[POOL.x0 - 3 * FT, GROUND + 8], [POOL.x0 + 4, GROUND + 8]], P.green, 2.6 * k, { alpha: gp });
      neon(ctx, [[POOL.x1 - 4, GROUND + 8], [POOL.x1 + 3 * FT, GROUND + 8]], P.green, 2.6 * k, { alpha: gp });
      neon(ctx, [[POOL.x0 + 14, GROUND + 6], [POOL.x0 + 32, POOL.bottom - 12], [POOL.x1 - 32, POOL.bottom - 12], [POOL.x1 - 14, GROUND + 6]], P.green, 2.6 * k, { alpha: gp });
      neon(ctx, [[POOL.x0 - 3 * FT, GROUND + 8], [DEV.pump[0], GROUND + 8], [DEV.pump[0], DEV.pump[1] + 20]], P.green, 2.6 * k, { alpha: gp });
      ctx.restore();
      pin(ctx, cam, [POOL.x1 + 40, GROUND + 8], '#8 SOLID Cu', gp, P.green, { dy: -90 });
      dim(ctx, cam, [POOL.x1, GROUND + 40], [POOL.x1 + 3 * FT, GROUND + 40], '3 FT', gp, P.green, { dy: 20 });
    }
    const pp = win(t, c.pump, c.a725);
    pin(ctx, cam, DEV.pump, 'GFCI · 680.21', pp, P.cyan, { dy: -100 });
    dim(ctx, cam, [DEV.poolRecep[0], 1400], [POOL.x0, 1400], '7.6 FT ≥ 6', prog(t, c.pump + 0.3, 0.7) * pp, P.cyan, { dy: -20 });
    // Class 2: its own run, its own space.
    const cp = win(t, c.thermo - 0.2);
    pin(ctx, cam, DEV.thermostat, 'CLASS 2 · 24 V', cp, P.violet, { dx: 30, dy: 90 });
    pin(ctx, cam, DEV.chime, 'DOORBELL', cp, P.violet, { dy: 90 });
    dim(ctx, cam, [2420, 1186], [2420, 1205], 'SEPARATED', prog(t, c.thermo + 0.3, 0.7) * cp, P.violet, { dx: 80 });
  },
});
