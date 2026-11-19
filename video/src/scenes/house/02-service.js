// Residential map 2/9 — sizing the service: Articles 220, 230 and 338.
// The load calculation tallies itself off the house, then the camera moves to
// the service: minimum rating, conductor sizing, SE cable, the outdoor
// emergency disconnect.
//
// Worked example (220.82 optional method, 2,400 ft² dwelling):
//   general lighting 2,400 × 3 VA ............. 7,200
//   2 small-appliance + 1 laundry × 1,500 ..... 4,500
//   range 12,000 · dryer 5,000 · DW 1,200 · WH 4,500
//   total general load ........................ 34,400 VA
//   10,000 + 40% × 24,400 ..................... 19,760 VA
//   + A/C at 100% (220.82(C)) ................. 5,000 VA
//   24,760 VA ÷ 240 V ......................... 103 A

import { P, FONT } from '../../config.js';
import { prog, easeOutCubic, easeInCubic } from '../../easing.js';
import { label } from '../../gfx.js';
import { chapter, win, dim, pin } from '../../house/chapter.js';
import { DEV, WH, METER, GROUND, SERVICE_DROP, zoomKit } from '../../house/world.js';

// "+12,000 VA" rising off a load as it is counted.
function tally(ctx, cam, at, text, age) {
  if (age <= 0 || age > 1.6) return;
  const { ts } = zoomKit(cam.zoom);
  const rise = easeOutCubic(prog(age, 0, 1.2)) * 90;
  const alpha = easeOutCubic(prog(age, 0, 0.25)) * (1 - easeInCubic(prog(age, 1.1, 0.5)));
  label(ctx, text, at[0], at[1] - 40 - rise, {
    family: FONT.mono, weight: 800, size: ts(22), align: 'center', color: P.yellow, alpha, glowColor: P.yellow, glowBlur: 14,
  });
}

export default chapter({
  id: 'service',
  part: 2,
  name: 'SIZING THE SERVICE',
  title: 'SIZING THE SERVICE',
  kicker: 'ART. 220 · 230 · 338',
  glow: P.yellow,
  transcript:
    'Article 220 sizes the service before a single wire is bought. ' +
    'Twenty-four hundred square feet at three volt-amps per square foot. ' +
    'Two small-appliance circuits, the laundry, range, dryer, dishwasher and water heater: thirty-four thousand four hundred volt-amps. ' +
    'The optional method counts the first ten thousand in full and forty percent of the rest, then adds the A/C. ' +
    "That's about one hundred three amps. Article 230 sets a one-hundred-amp minimum. " +
    'We install two hundred for the future, bring it in with SE cable from Article 338, ' +
    'and mount the emergency disconnect outside, where firefighters can reach it.',
  cues: {
    a220: 'Article 220',
    sqft: 'Twenty-four hundred',
    small: 'Two small-appliance',
    laundry: 'the laundry',
    range: 'range,',
    dryer: 'dryer,',
    dish: 'dishwasher',
    wh: 'water heater:',
    total: 'thirty-four thousand',
    optional: 'The optional method',
    ac: 'adds the A/C',
    amps: 'about one hundred three',
    a230: 'Article 230',
    future: 'two hundred for the future',
    se: 'SE cable',
    disconnect: 'emergency disconnect',
  },
  codes: (c) => [
    [0, 'ARTICLE 220', 'BRANCH, FEEDER + SERVICE LOADS'],
    [c.optional, '220.82', 'DWELLING · OPTIONAL METHOD'],
    [c.a230, 'ARTICLE 230', 'SERVICES'],
    [c.future, '310.12', 'DWELLING SERVICE CONDUCTORS'],
    [c.se, 'ARTICLE 338', 'SERVICE-ENTRANCE CABLE'],
    [c.disconnect, '230.85', 'EMERGENCY DISCONNECTS'],
  ],
  shots: (c) => [
    { at: 0, x: 1560, y: 1300, zoom: 0.5, sy: 320 },
    { at: c.a230 - 0.35, dur: 1.1, x: 330, y: 1230, zoom: 1.0, sy: 470 },
    { at: c.disconnect - 0.25, dur: 0.8, x: 520, y: 1345, zoom: 2.1 },
  ],
  focus: (t, c) => {
    const end = c.a230 - 0.2;
    return {
      house: win(t, c.sqft, c.small),
      sa: win(t, c.small, end),
      laundry: win(t, c.laundry, end),
      range: win(t, c.range, end),
      dryer: win(t, c.dryer, end),
      dw: win(t, c.dish, end),
      wh: win(t, c.wh, end),
      ac: win(t, c.ac, end),
      panel: win(t, c.amps - 0.2),
      service: win(t, c.a230 - 0.2),
      se: win(t, c.se),
      disconnect: win(t, c.disconnect),
    };
  },
  sheets: (c) => [
    {
      x: 40, y: 512, w: 820, at: c.sqft - 0.3, until: c.a230 - 0.2, title: 'ARTICLE 220 · LOAD CALCULATION',
      rows: [
        { at: c.sqft, l: 'GENERAL LIGHTING  2,400 ft² × 3 VA', r: '7,200' },
        { at: c.small, l: 'SMALL APPLIANCE  2 × 1,500 VA', r: '3,000' },
        { at: c.laundry, l: 'LAUNDRY  1 × 1,500 VA', r: '1,500' },
        { at: c.range, l: 'RANGE  (NAMEPLATE)', r: '12,000' },
        { at: c.dryer, l: 'DRYER', r: '5,000' },
        { at: c.dish, l: 'DISHWASHER', r: '1,200' },
        { at: c.wh, l: 'WATER HEATER', r: '4,500' },
        { at: c.total, l: 'TOTAL GENERAL LOAD', r: '34,400 VA', strong: true, rule: true },
        { at: c.optional, l: '220.82(B)  10,000 + 40% × 24,400', r: '19,760' },
        { at: c.ac, l: '220.82(C)  A/C AT 100%', r: '+ 5,000' },
        { at: c.amps, l: '24,760 VA ÷ 240 V', r: '103 A', strong: true, rule: true },
      ],
    },
  ],
  cards: (c) => [
    { at: c.a220, num: 'ART. 220', title: 'LOAD CALCULATIONS', accent: P.yellow, lines: ['220.82 OPTIONAL METHOD', 'FIRST 10 kVA AT 100%', 'REMAINDER AT 40%'] },
    { at: c.a230, num: 'ART. 230', title: 'SERVICES', accent: P.cyan, lines: ['230.79(C) 100 A MINIMUM', '230.70 NEAREST POINT OF ENTRY'] },
    { at: c.future, num: '310.12', title: 'DWELLING SERVICE CONDUCTORS', accent: P.copper, lines: ['200 A × 83% = 166 A', '→ 2/0 Cu  OR  4/0 Al'] },
    { at: c.se, num: 'ART. 338', title: 'SERVICE-ENTRANCE CABLE', accent: P.yellow, lines: ['SE · SER · USE', 'SERVICES AND FEEDERS'] },
    { at: c.disconnect, num: '230.85', title: 'EMERGENCY DISCONNECT', accent: P.red, border: 'red', lines: ['OUTDOORS · READILY ACCESSIBLE', 'ONE- AND TWO-FAMILY DWELLINGS'] },
  ],
  world(ctx, view) {
    const { t, cam, c } = view;
    tally(ctx, cam, [1590, 1080], '+7,200 VA', t - c.sqft);
    tally(ctx, cam, DEV.sa[1], '+3,000', t - c.small);
    tally(ctx, cam, DEV.laundry, '+1,500', t - c.laundry);
    tally(ctx, cam, DEV.range, '+12,000', t - c.range);
    tally(ctx, cam, DEV.dryer, '+5,000', t - c.dryer);
    tally(ctx, cam, DEV.dw, '+1,200', t - c.dish);
    tally(ctx, cam, [WH.x + WH.w / 2, WH.y], '+4,500', t - c.wh);
    tally(ctx, cam, [2726, 1414], '+5,000 A/C', t - c.ac);
    // 230.24(B): the drop clears residential property and driveways by 12 ft.
    const low = SERVICE_DROP.reduce((a, b) => (b[1] > a[1] ? b : a));
    dim(ctx, cam, [low[0], GROUND], [low[0], low[1] + 6], '≥ 12 FT · 230.24', win(t, c.a230 + 0.3, c.disconnect - 0.4), P.cyan, { dx: 70 });
    pin(ctx, cam, [METER.x + 30, METER.y + 67], 'SERVICE DISCONNECT · OUTSIDE', win(t, c.disconnect + 0.2), P.red, { dx: -40, dy: 90 });
    pin(ctx, cam, [570, 1330], 'SE CABLE', win(t, c.se, c.disconnect), P.yellow, { dy: -70 });
  },
});
