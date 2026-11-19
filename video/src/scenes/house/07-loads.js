// Residential map 7/9 — appliances, fixed heat and motors: Articles 422, 424
// and 430, with 100 (continuous load) and 240.4(G) handing motors to 430.
//
//   422.13  4,500 W ÷ 240 V = 18.75 A × 125% = 23.4 A → 30 A on #10 Cu
//   424.3(B) 20 A circuit ÷ 125% = 16 A × 240 V = 3,840 W maximum
//   430     1 HP, 230 V: Table 430.248 FLC 8.0 A; conductors 125% = 10 A
//           (#14 Cu); inverse-time breaker up to 250% (Table 430.52) = 20 A

import { P } from '../../config.js';
import { chapter, win, pin, dim } from '../../house/chapter.js';
import { WH, DEV, WELL, GROUND, TRENCH_Y } from '../../house/world.js';
import { prog } from '../../easing.js';

const SHEET = { x: 40, y: 600, w: 760 };

export default chapter({
  id: 'loads',
  part: 7,
  name: 'APPLIANCES, HEAT & MOTORS',
  title: 'THE LOADS',
  kicker: 'ART. 422 · 424 · 430',
  glow: P.copper,
  transcript:
    'Now the loads. Article 422 treats a storage water heater as a continuous load: forty-five hundred watts is ' +
    'eighteen point seven five amps, and times 125 percent, about twenty-three and a half. ' +
    "That's a thirty-amp circuit on ten-gauge copper. " +
    'Article 424 does the same for baseboard heat: a twenty-amp, two-forty circuit carries thirty-eight hundred forty watts, maximum. ' +
    'And Article 430 is why a one-horsepower well pump can run fourteen-gauge on a twenty-amp breaker. ' +
    'The overload protection is handled separately, so Article 240 hands that decision to 430.',
  cues: {
    loads: 'Now the loads',
    a422: 'Article 422',
    cont: 'continuous load',
    watts: 'forty-five hundred watts',
    times: 'times 125 percent',
    thirty: 'thirty-amp circuit',
    a424: 'Article 424',
    base: 'baseboard heat',
    max: 'thirty-eight hundred forty',
    a430: 'Article 430',
    pump: 'well pump',
    g14: 'fourteen-gauge',
    overload: 'overload protection',
    hands: 'hands that decision',
  },
  codes: (c) => [
    [0, 'ARTICLE 422', 'APPLIANCES'],
    [c.a422, '422.13', 'STORAGE-TYPE WATER HEATERS'],
    [c.a424, 'ARTICLE 424', 'FIXED ELECTRIC SPACE HEATING'],
    [c.a430, 'ARTICLE 430', 'MOTORS + MOTOR CIRCUITS'],
    [c.hands, '240.4(G)', 'SPECIFIC CONDUCTOR APPLICATIONS'],
  ],
  shots: (c) => [
    { at: 0, x: 1500, y: 1330, zoom: 0.55, sy: 330 },
    { at: c.a422 - 0.2, dur: 0.9, x: 860, y: 1400, zoom: 1.8, sy: 330 },
    { at: c.a424 - 0.25, dur: 0.9, x: 1900, y: 1430, zoom: 1.8, sy: 330 },
    { at: c.a430 - 0.25, dur: 1.0, x: 300, y: 1600, zoom: 0.95, sy: 330 },
  ],
  focus: (t, c) => ({
    house: win(t, 0.2, c.a422),
    wh: win(t, c.a422 - 0.2, c.a424),
    base: win(t, c.a424 - 0.2, c.a430),
    well: win(t, c.a430 - 0.2),
    wellPump: win(t, c.a430 - 0.2),
  }),
  sheets: (c) => [
    {
      ...SHEET, at: c.watts - 0.3, until: c.a424 - 0.15, title: '422.13 · STORAGE WATER HEATER',
      rows: [
        { at: c.watts, l: '4,500 W ÷ 240 V', r: '18.75 A' },
        { at: c.times, l: '× 125%  (CONTINUOUS · ART. 100)', r: '23.4 A' },
        { at: c.thirty, l: '240.4(D) · #10 Cu', r: '30 A', strong: true, rule: true },
      ],
    },
    {
      ...SHEET, at: c.base - 0.2, until: c.a430 - 0.15, title: '424.3(B) · BASEBOARD HEAT · 240 V',
      rows: [
        { at: c.base + 0.3, l: '20 A CIRCUIT ÷ 125%', r: '16 A' },
        { at: c.max, l: '16 A × 240 V', r: '3,840 W', strong: true, rule: true },
      ],
    },
    {
      ...SHEET, at: c.pump - 0.3, title: 'ARTICLE 430 · 1 HP WELL PUMP · 230 V',
      rows: [
        { at: c.pump, l: 'T430.248 FULL-LOAD CURRENT', r: '8.0 A' },
        { at: c.g14, l: '430.22 CONDUCTORS × 125%', r: '10 A → #14' },
        { at: c.overload, l: 'T430.52 INVERSE-TIME BREAKER ≤ 250%', r: '20 A', strong: true, rule: true },
      ],
    },
  ],
  cards: (c) => [
    { at: c.a422, num: 'ART. 422', title: 'APPLIANCES', accent: P.copper, lines: ['422.13 WATER HEATER', 'CONTINUOUS · SIZE AT 125%'] },
    { at: c.a424, num: 'ART. 424', title: 'FIXED SPACE HEATING', accent: P.red, lines: ['424.3(B) 125% OF THE LOAD', '424.19 DISCONNECTING MEANS'] },
    { at: c.a430, num: 'ART. 430', title: 'MOTORS', accent: P.cyan, lines: ['430.6(A) USE TABLE FLC,', 'NOT THE NAMEPLATE'] },
    { at: c.hands, num: '240.4(G)', title: 'THE HAND-OFF', accent: P.yellow, lines: ['MOTOR CIRCUITS → ARTICLE 430', 'OVERLOADS SIZED SEPARATELY'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    pin(ctx, cam, [WH.x + WH.w / 2, WH.y + 10], '4,500 W · 240 V', win(t, c.watts, c.a424), P.copper, { dx: 140, dy: -50, align: 'left' });
    pin(ctx, cam, [780, 1316], '#10 Cu · 30 A', win(t, c.thirty, c.a424), P.yellow, { dy: 60 });
    pin(ctx, cam, [(DEV.base[0] + DEV.base[1]) / 2, 1474], '20 A · 240 V', win(t, c.base, c.a430), P.red, { dy: -90 });
    pin(ctx, cam, DEV.wellPump, '1 HP · 230 V', win(t, c.pump, Infinity), P.cyan, { dx: 140, dy: -40, align: 'left' });
    pin(ctx, cam, [400, TRENCH_Y], '#14 Cu UF · 20 A BREAKER', win(t, c.g14), P.yellow, { dy: -90 });
    dim(ctx, cam, [WELL.x - 60, GROUND], [WELL.x - 60, TRENCH_Y], '24 IN', prog(t, c.g14, 0.7), P.yellow, { dx: -50 });
  },
});
