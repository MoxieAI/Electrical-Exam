// Residential map 4/9 — overcurrent protection and branch circuits:
// Articles 240 and 210. Breakers sized to the wire, where breakers may not go,
// the required dwelling circuits, receptacle spacing, GFCI and AFCI.

import { P } from '../../config.js';
import { prog } from '../../easing.js';
import { chapter, win, dim, pin, cross, zone } from '../../house/chapter.js';
import { PANEL, DEV, COUNTER, GROUND, FT, ROOMS } from '../../house/world.js';

// Breaker slots, left column then right column per row (see world.js).
const SLOTS = [
  ['20', P.yellow], ['30', P.copper],
  ['20', '#FFB020'], ['30', P.copper],
  ['20', P.cyan], ['50', P.copper],
  ['20', P.green], ['50', P.copper],
  ['15', P.magenta], ['30', P.copper],
  ['15', P.violet], ['30', P.copper],
  ['15', '#FF8AF0'], ['20', P.red],
  ['20', P.cyan], ['20', P.red],
];

const room = (id) => ROOMS.find((r) => r.id === id);
const mid = (id) => (room(id).x0 + room(id).x1) / 2;

export default chapter({
  id: 'branch-circuits',
  part: 4,
  name: 'BRANCH CIRCUITS & BREAKERS',
  title: 'BRANCH CIRCUITS',
  kicker: 'ART. 240 · 210',
  glow: P.yellow,
  transcript:
    'Article 240 protects the wire, not the appliance: fourteen-gauge copper on fifteen amps, twelve on twenty, ten on thirty. ' +
    'And no breakers in bathrooms or clothes closets. ' +
    'Article 210 lays out the branch circuits: two twenty-amp small-appliance circuits for the kitchen, ' +
    'a twenty-amp laundry circuit, and a twenty-amp circuit for the bathroom receptacles. ' +
    'No point along a wall more than six feet from a receptacle. No spot on a countertop more than two feet from one. ' +
    'GFCI wherever water or earth is close, and AFCI throughout the living spaces.',
  cues: {
    a240: 'Article 240',
    wire: 'protects the wire',
    g14: 'fourteen-gauge',
    g12: 'twelve on twenty',
    g10: 'ten on thirty',
    nobreak: 'no breakers in bathrooms',
    a210: 'Article 210',
    sa: 'two twenty-amp small-appliance',
    laundry: 'laundry circuit',
    bath: 'bathroom receptacles',
    six: 'six feet from a receptacle',
    counter: 'on a countertop',
    gfci: 'GFCI wherever',
    afci: 'AFCI throughout',
  },
  codes: (c) => [
    [0, 'ARTICLE 240', 'OVERCURRENT PROTECTION'],
    [c.wire, '240.4(D)', 'SMALL CONDUCTORS'],
    [c.nobreak, '240.24', 'LOCATION IN OR ON PREMISES'],
    [c.a210, 'ARTICLE 210', 'BRANCH CIRCUITS'],
    [c.sa, '210.11(C)', 'DWELLING UNITS'],
    [c.six, '210.52', 'DWELLING RECEPTACLE OUTLETS'],
    [c.gfci, '210.8(A)', 'GFCI · DWELLING UNITS'],
    [c.afci, '210.12', 'ARC-FAULT CIRCUIT INTERRUPTERS'],
  ],
  shots: (c) => [
    { at: 0, x: 650, y: 1366, zoom: 2.7 },
    { at: c.nobreak - 0.25, dur: 0.9, x: 1615, y: 1370, zoom: 1.1 },
    { at: c.sa - 0.35, dur: 0.9, x: 1150, y: 1380, zoom: 1.4 },
    { at: c.laundry - 0.25, dur: 0.7, x: 770, y: 1410, zoom: 1.6 },
    { at: c.bath - 0.3, dur: 0.7, x: 1640, y: 1390, zoom: 1.4 },
    { at: c.six - 0.3, dur: 0.8, x: 2005, y: 1420, zoom: 1.4 },
    { at: c.counter - 0.25, dur: 0.8, x: 1130, y: 1400, zoom: 1.7 },
    { at: c.gfci - 0.25, dur: 1.1, x: 1820, y: 1360, zoom: 0.5 },
  ],
  focus: (t, c) => {
    const on = (rating) => (rating === '15' ? win(t, c.g14, c.nobreak) : rating === '20' ? win(t, c.g12, c.nobreak) : rating === '30' ? win(t, c.g10, c.nobreak) : 0);
    return {
      panel: win(t, 0, c.nobreak),
      ratings: SLOTS.map(([text, color]) => ({ text, color, f: on(text) })),
      bath: win(t, c.nobreak, c.a210) + win(t, c.bath, c.six),
      sa: win(t, c.sa, c.laundry) + win(t, c.counter, c.gfci),
      laundry: win(t, c.laundry, c.bath),
      bathRecep: win(t, c.bath, c.six),
      bedRecep: win(t, c.six, c.counter),
      gfci: win(t, c.gfci),
      afci: win(t, c.afci),
      outdoor: win(t, c.gfci),
      garageRecep: win(t, c.gfci),
    };
  },
  cards: (c) => [
    { at: c.a240, num: 'ART. 240', title: 'OVERCURRENT PROTECTION', accent: P.yellow, lines: ['240.4(D) SMALL-CONDUCTOR RULE', '#14 → 15 A · #12 → 20 A · #10 → 30 A'] },
    { at: c.nobreak, num: '240.24', title: 'OCPD LOCATION', accent: P.red, border: 'red', lines: ['(E) NOT IN BATHROOMS', '(D) NOT IN CLOTHES CLOSETS'] },
    { at: c.a210, num: '210.11(C)', title: 'REQUIRED BRANCH CIRCUITS', accent: P.cyan, lines: ['2 × 20 A SMALL APPLIANCE', '20 A LAUNDRY · 20 A BATHROOM'] },
    { at: c.six, num: '210.52', title: 'RECEPTACLE OUTLETS', accent: P.magenta, lines: ['(A) ≤ 6 FT ALONG THE FLOOR LINE', '(C) ≤ 24 IN ALONG COUNTERTOPS'] },
    { at: c.gfci, num: '210.8 · 210.12', title: 'GFCI + AFCI', accent: P.cyan, lines: ['GFCI: KITCHEN · BATH · LAUNDRY', 'GARAGE · OUTDOORS', 'AFCI: KITCHEN · BEDROOMS · LIVING'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.68, 1384], '#14 Cu → 15 A', win(t, c.g14, c.nobreak), P.magenta, { dx: 70, dy: -72, align: 'left', size: 15 });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.3, 1338], '#12 Cu → 20 A', win(t, c.g12, c.nobreak), P.yellow, { dx: -64, dy: -40, align: 'right', size: 15 });
    pin(ctx, cam, [PANEL.x + PANEL.w * 0.68, 1338], '#10 Cu → 30 A', win(t, c.g10, c.nobreak), P.copper, { dx: 70, dy: -40, align: 'left', size: 15 });
    // No overcurrent devices in bathrooms.
    const nb = win(t, c.nobreak, c.a210);
    cross(ctx, cam, [mid('bath'), 1330], 120, prog(t, c.nobreak + 0.1, 0.6) * nb);
    pin(ctx, cam, [mid('bath'), 1390], 'NO PANELBOARD HERE', nb, P.red, { dy: 70 });
    // Required circuits.
    pin(ctx, cam, DEV.sa[0], '20 A SA-1', win(t, c.sa, c.laundry), P.yellow, { dy: -80 });
    pin(ctx, cam, DEV.sa[2], '20 A SA-2', win(t, c.sa + 0.3, c.laundry), '#FFB020', { dy: -80 });
    pin(ctx, cam, DEV.laundry, '20 A LAUNDRY', win(t, c.laundry, c.bath), P.green, { dy: -80 });
    pin(ctx, cam, DEV.bathRecep, '20 A BATH · GFCI', win(t, c.bath, c.six), P.cyan, { dy: -90 });
    // 210.52(A): every point on the floor line within 6 ft of a receptacle.
    const sp = win(t, c.six, c.counter);
    const [a, b] = DEV.bedRecep;
    const y = GROUND - 8;
    dim(ctx, cam, [room('bed').x0, y], [a[0], y], '6 FT', prog(t, c.six, 0.7) * sp, P.magenta, { dy: -26 });
    dim(ctx, cam, [a[0], y], [b[0], y], '6 FT', prog(t, c.six + 0.3, 0.7) * sp, P.magenta, { dy: -26 });
    dim(ctx, cam, [b[0], y], [room('bed').x1, y], '2.6', prog(t, c.six + 0.6, 0.7) * sp, P.magenta, { dy: -26 });
    // 210.52(C): every point on the countertop within 24 in of a receptacle.
    const cp = win(t, c.counter, c.gfci);
    DEV.sa.forEach(([x], i) => {
      zone(ctx, cam, Math.max(COUNTER.x0, x - 2 * FT), COUNTER.y - 10, Math.min(COUNTER.x1, x + 2 * FT), COUNTER.y, P.yellow, prog(t, c.counter + i * 0.2, 0.5) * cp);
    });
    dim(ctx, cam, [DEV.sa[0][0], COUNTER.y - 30], [DEV.sa[0][0] + 2 * FT, COUNTER.y - 30], '24 IN', prog(t, c.counter + 0.4, 0.6) * cp, P.yellow, { dy: -20 });
    // GFCI and AFCI labels over the washes.
    const gp = win(t, c.gfci);
    for (const id of ['mech', 'kitchen', 'bath']) pin(ctx, cam, [mid(id), 1300], 'GFCI', gp, P.cyan, { dy: -70, size: 18 });
    pin(ctx, cam, [3115, 1300], 'GFCI', gp, P.cyan, { dy: -70, size: 18 });
    pin(ctx, cam, DEV.outdoor, 'GFCI', gp, P.cyan, { dx: 40, dy: -150, size: 18 });
    const ap = win(t, c.afci);
    for (const id of ['bed', 'living']) pin(ctx, cam, [mid(id), 1300], 'AFCI', ap, P.magenta, { dy: -70, size: 18 });
    for (const id of ['mech', 'kitchen']) pin(ctx, cam, [mid(id), 1440], 'AFCI', ap, P.magenta, { dy: 50, size: 18 });
  },
});
