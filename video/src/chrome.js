// Liquid chrome engine.
//
// A small tileable scalar field is recomputed every frame from domain-warped
// sines, then mapped through colour ramps with a hard "horizon" break (the
// thing that makes a gradient read as polished metal). Each ramp becomes a
// repeating canvas pattern, so any text, stroke or shape filled with it looks
// like flowing mirror-metal reflecting a moving environment.

import { createCanvas, ImageData } from '@napi-rs/canvas';

const N = 320;
const TAU = Math.PI * 2;

function hexToRgb(hex) {
  const v = parseInt(hex.slice(1), 16);
  return [(v >> 16) & 255, (v >> 8) & 255, v & 255];
}

// Build a 1024-entry packed-RGBA lookup from [position, hex] stops.
function makeLut(stops) {
  const lut = new Uint32Array(1024);
  const pts = stops.map(([p, hex]) => [p, hexToRgb(hex)]);
  for (let i = 0; i < 1024; i++) {
    const f = i / 1023;
    let k = 0;
    while (k < pts.length - 2 && f > pts[k + 1][0]) k++;
    const [p0, c0] = pts[k];
    const [p1, c1] = pts[k + 1];
    const u = Math.min(1, Math.max(0, (f - p0) / (p1 - p0 || 1)));
    const r = c0[0] + (c1[0] - c0[0]) * u;
    const g = c0[1] + (c1[1] - c0[1]) * u;
    const b = c0[2] + (c1[2] - c0[2]) * u;
    lut[i] = (255 << 24) | (b << 16) | (g << 8) | r; // little-endian RGBA
  }
  return lut;
}

// Metal ramp for a single hue: shadow -> body -> flare, broken by a horizon.
function metal(shadow, low, body, flare, hot) {
  return [
    [0.0, shadow],
    [0.16, low],
    [0.36, body],
    [0.46, flare],
    [0.5, hot],
    [0.545, shadow],
    [0.62, low],
    [0.78, body],
    [0.9, hot],
    [1.0, low],
  ];
}

const RAMPS = {
  chrome: metal('#080A16', '#3A4262', '#AEB8D8', '#F2F6FF', '#FFFFFF'),
  dark: metal('#04040C', '#141830', '#3A4268', '#8E9AC8', '#C8D2F4'),
  gold: metal('#140B00', '#6E4A00', '#E0A800', '#FFE45C', '#FFFBE0'),
  copper: metal('#120602', '#5E2A0E', '#D97736', '#FFC08A', '#FFF0E0'),
  red: metal('#14020A', '#6A0A24', '#FF2A54', '#FF8FA6', '#FFE8EE'),
  cyan: metal('#01101A', '#045A72', '#00C8E8', '#8CF4FF', '#F0FDFF'),
  green: metal('#02140E', '#0B6A4A', '#2EE8A0', '#A8FFE0', '#F0FFFA'),
  // Oil-slick iridescence: the whole spectrum folded over a chrome base.
  holo: [
    [0.0, '#0A0620'],
    [0.12, '#5B2BE0'],
    [0.26, '#00E5FF'],
    [0.38, '#E8FBFF'],
    [0.46, '#FFFFFF'],
    [0.5, '#FF3DF2'],
    [0.545, '#12062E'],
    [0.64, '#8A5CFF'],
    [0.76, '#00E5FF'],
    [0.86, '#FFE8FF'],
    [0.93, '#FF3DF2'],
    [1.0, '#3A1AA8'],
  ],
};

export class LiquidChrome {
  constructor() {
    this.index = new Uint16Array(N * N);
    this.frame = -1;
    this.variants = new Map();
    for (const name of Object.keys(RAMPS)) {
      const canvas = createCanvas(N, N);
      const ctx = canvas.getContext('2d');
      const pixels = new Uint8ClampedArray(N * N * 4);
      this.variants.set(name, {
        canvas,
        ctx,
        pixels,
        packed: new Uint32Array(pixels.buffer),
        image: new ImageData(pixels, N, N),
        lut: makeLut(RAMPS[name]),
        stamp: -1,
      });
    }
  }

  // Advance the flow field to `time` seconds. Call once per frame.
  update(time) {
    this.frame++;
    const t = time;
    const idx = this.index;
    for (let y = 0; y < N; y++) {
      const v = (y / N) * TAU;
      const sy = Math.sin(v + t * 0.52);
      const s2y = Math.sin(2 * v - t * 0.31);
      const row = y * N;
      for (let x = 0; x < N; x++) {
        const u = (x / N) * TAU;
        const w1 = Math.sin(u + 1.25 * sy + t * 0.33);
        const w2 = Math.sin(v + 0.9 * Math.sin(u - t * 0.44) + 0.6 * s2y);
        const w3 = Math.sin(u + v + 1.3 * w1 + 0.8 * w2 + t * 0.27);
        const f = 0.5 + 0.5 * Math.sin(1.9 * w3 + 1.1 * w1 - 0.7 * w2);
        idx[row + x] = (f * 1023) | 0;
      }
    }
  }

  // Canvas holding this frame's texture for a ramp (computed lazily).
  texture(name = 'chrome') {
    const v = this.variants.get(name);
    if (!v) throw new Error(`Unknown chrome variant "${name}"`);
    if (v.stamp !== this.frame) {
      const { packed, lut } = v;
      const idx = this.index;
      for (let i = 0; i < idx.length; i++) packed[i] = lut[idx[i]];
      v.ctx.putImageData(v.image, 0, 0);
      v.stamp = this.frame;
    }
    return v.canvas;
  }

  // Repeating pattern of a ramp. `scale` stretches the reflection (bigger =
  // broader, calmer bands); `ox`/`oy` anchor it so neighbouring shapes differ.
  pattern(ctx, name = 'chrome', scale = 1, ox = 0, oy = 0) {
    const pat = ctx.createPattern(this.texture(name), 'repeat');
    pat.setTransform({ a: scale, b: 0, c: 0, d: scale, e: ox, f: oy });
    return pat;
  }
}
