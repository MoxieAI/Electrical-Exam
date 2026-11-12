// Dark cosmic backdrop and the optical-illusion layers that sit behind each
// scene: nebulae, twinkling stars, moiré rings, a perspective time tunnel,
// lens-warped grids, a twisting op-art sunburst and a Penrose triangle.

import { createCanvas } from '@napi-rs/canvas';
import { W, H, P } from './config.js';
import { rgba, rng, glow, TAU } from './gfx.js';

const PAD = 160; // nebula plates are oversized so they can drift

const NEBULAE = {
  violet: ['#3A1466', '#1B1464', '#0B4A5F', '#5A0F4F', '#24108A'],
  ember: ['#5A0F2A', '#3A1466', '#6A1A0A', '#1B1464', '#4A0A3A'],
  tide: ['#0B4A5F', '#102A8A', '#0A5A6A', '#24108A', '#06304A'],
  aurum: ['#4A2E0A', '#3A1466', '#24108A', '#5A0F4F', '#0B4A5F'],
};

function buildNebula(colors, seed) {
  const w = W + PAD * 2;
  const h = H + PAD * 2;
  const canvas = createCanvas(w, h);
  const ctx = canvas.getContext('2d');
  const base = ctx.createRadialGradient(w * 0.5, h * 0.45, 0, w * 0.5, h * 0.5, w * 0.7);
  base.addColorStop(0, '#0C0924');
  base.addColorStop(0.55, '#06051A');
  base.addColorStop(1, P.void);
  ctx.fillStyle = base;
  ctx.fillRect(0, 0, w, h);

  const r = rng(seed);
  ctx.globalCompositeOperation = 'lighter';
  for (let i = 0; i < 46; i++) {
    const x = r() * w;
    const y = r() * h;
    const rad = 140 + r() * 460;
    const color = colors[(r() * colors.length) | 0];
    const g = ctx.createRadialGradient(x, y, 0, x, y, rad);
    g.addColorStop(0, rgba(color, 0.1 + r() * 0.16));
    g.addColorStop(0.5, rgba(color, 0.05));
    g.addColorStop(1, rgba(color, 0));
    ctx.fillStyle = g;
    ctx.fillRect(x - rad, y - rad, rad * 2, rad * 2);
  }
  // Faint static dust; the bright stars are drawn live so they can twinkle.
  for (let i = 0; i < 900; i++) {
    ctx.fillStyle = `rgba(210,220,255,${0.08 + r() * 0.3})`;
    ctx.fillRect(r() * w, r() * h, 1 + r() * 1.2, 1 + r() * 1.2);
  }
  return canvas;
}

function buildVignette() {
  const canvas = createCanvas(W, H);
  const ctx = canvas.getContext('2d');
  const g = ctx.createRadialGradient(W / 2, H / 2, H * 0.42, W / 2, H / 2, W * 0.66);
  g.addColorStop(0, 'rgba(0,0,0,0)');
  g.addColorStop(1, 'rgba(0,0,4,0.72)');
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, W, H);
  return canvas;
}

function buildGrain(seed) {
  const size = 512;
  const canvas = createCanvas(size, size);
  const ctx = canvas.getContext('2d');
  const img = ctx.createImageData(size, size);
  const r = rng(seed);
  for (let i = 0; i < img.data.length; i += 4) {
    const v = (r() * 255) | 0;
    img.data[i] = v;
    img.data[i + 1] = v;
    img.data[i + 2] = v;
    img.data[i + 3] = 255;
  }
  ctx.putImageData(img, 0, 0);
  return canvas;
}

export class Cosmos {
  constructor() {
    this.plates = {};
    let seed = 11;
    for (const [name, colors] of Object.entries(NEBULAE)) {
      this.plates[name] = buildNebula(colors, seed);
      seed += 97;
    }
    this.vignette = buildVignette();
    this.grain = [buildGrain(5), buildGrain(6), buildGrain(7)];
    const r = rng(2026);
    this.stars = Array.from({ length: 170 }, () => ({
      x: r() * W,
      y: r() * H,
      size: 0.8 + r() * r() * 2.6,
      phase: r() * TAU,
      rate: 0.6 + r() * 2.2,
      depth: 0.2 + r() * 0.8,
      tint: r() < 0.2 ? P.cyan : r() < 0.35 ? '#FFC8F8' : '#FFFFFF',
    }));
  }

  // Nebula plate plus live stars. `shift` adds parallax from a scene camera.
  draw(ctx, time, name = 'violet', shift = { x: 0, y: 0 }) {
    const dx = Math.sin(time * 0.07) * 90 - shift.x * 0.04;
    const dy = Math.cos(time * 0.05) * 55 - shift.y * 0.04;
    const clampPad = (v) => Math.max(-PAD, Math.min(PAD, v));
    ctx.drawImage(this.plates[name], -PAD + clampPad(dx), -PAD + clampPad(dy));

    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    for (const s of this.stars) {
      const tw = 0.45 + 0.55 * Math.sin(time * s.rate + s.phase);
      const x = (((s.x - shift.x * 0.1 * s.depth + Math.sin(time * 0.05 + s.phase) * 14 * s.depth) % W) + W) % W;
      const y = (((s.y - shift.y * 0.1 * s.depth) % H) + H) % H;
      ctx.fillStyle = rgba(s.tint, 0.35 + 0.6 * tw);
      ctx.beginPath();
      ctx.arc(x, y, s.size * (0.7 + 0.4 * tw), 0, TAU);
      ctx.fill();
      if (s.size > 2.4) {
        const len = s.size * 5 * tw;
        ctx.strokeStyle = rgba(s.tint, 0.35 * tw);
        ctx.lineWidth = 1;
        ctx.beginPath();
        ctx.moveTo(x - len, y);
        ctx.lineTo(x + len, y);
        ctx.moveTo(x, y - len);
        ctx.lineTo(x, y + len);
        ctx.stroke();
      }
    }
    ctx.restore();
  }

  finish(ctx, frame) {
    ctx.drawImage(this.vignette, 0, 0);
    // A whisper of film grain: dithers the dark gradients so H.264 can't band them.
    ctx.save();
    ctx.globalAlpha = 0.035;
    ctx.globalCompositeOperation = 'overlay';
    const g = this.grain[frame % this.grain.length];
    const ox = (frame * 173) % 512;
    const oy = (frame * 311) % 512;
    for (let y = -oy; y < H; y += 512) {
      for (let x = -ox; x < W; x += 512) ctx.drawImage(g, x, y);
    }
    ctx.restore();
  }
}

// ------------------------------------------------------- optical illusions

// Two ring families sliding over each other: their beat pattern shimmers.
export function moireRings(ctx, cx, cy, time, o = {}) {
  const { count = 46, spacing = 16, color = P.violet, alpha = 0.3, drift = 26, width = 1.6, inner = 0 } = o;
  if (alpha <= 0) return;
  const ox = Math.sin(time * 0.6) * drift;
  const oy = Math.cos(time * 0.43) * drift * 0.7;
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  ctx.lineWidth = width;
  for (let pass = 0; pass < 2; pass++) {
    const px = cx + (pass ? ox : -ox);
    const py = cy + (pass ? oy : -oy);
    ctx.strokeStyle = rgba(pass ? color : P.cyan, alpha * (pass ? 1 : 0.7));
    ctx.beginPath();
    for (let i = 1; i <= count; i++) {
      const r = inner + i * spacing;
      ctx.moveTo(px + r, py);
      ctx.arc(px, py, r, 0, TAU);
    }
    ctx.stroke();
  }
  ctx.restore();
}

// Rings rushing out of a vanishing point with radial spokes: a time tunnel.
export function tunnel(ctx, cx, cy, time, o = {}) {
  const { alpha = 0.3, color = P.violet, accent = P.cyan, speed = 0.35, rings = 16, spokes = 28, twist = 0.25 } = o;
  if (alpha <= 0) return;
  const maxR = Math.hypot(W, H) * 0.62;
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  for (let i = 0; i < rings; i++) {
    // Depth eases toward the viewer so rings accelerate as they pass.
    const z = (i + ((time * speed) % 1)) / rings;
    const r = maxR * z * z * z;
    if (r < 4) continue;
    ctx.strokeStyle = rgba(i % 2 ? color : accent, alpha * Math.min(1, z * 2.2));
    ctx.lineWidth = 1 + z * 5;
    ctx.beginPath();
    ctx.ellipse(cx, cy, r, r * 0.62, Math.sin(time * 0.2) * 0.08, 0, TAU);
    ctx.stroke();
  }
  const spin = Math.sin(time * 0.17) * twist;
  ctx.lineWidth = 1.2;
  for (let i = 0; i < spokes; i++) {
    const a = (i / spokes) * TAU + spin;
    const g = ctx.createLinearGradient(cx, cy, cx + Math.cos(a) * maxR, cy + Math.sin(a) * maxR * 0.62);
    g.addColorStop(0, rgba(color, 0));
    g.addColorStop(0.25, rgba(color, alpha * 0.35));
    g.addColorStop(1, rgba(accent, alpha * 0.9));
    ctx.strokeStyle = g;
    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.lineTo(cx + Math.cos(a) * maxR, cy + Math.sin(a) * maxR * 0.62);
    ctx.stroke();
  }
  ctx.restore();
}

// Grid pushed through a wandering lens: flat lines that appear to bulge.
export function warpGrid(ctx, time, o = {}) {
  const { alpha = 0.22, color = P.violet, cell = 60, strength = 0.55, radius = 520, x0 = 0, x1 = W, y0 = 0, y1 = H } = o;
  if (alpha <= 0) return;
  const lx = (x0 + x1) / 2 + Math.sin(time * 0.31) * (x1 - x0) * 0.22;
  const ly = (y0 + y1) / 2 + Math.cos(time * 0.23) * (y1 - y0) * 0.2;
  const bulge = strength * (0.75 + 0.25 * Math.sin(time * 0.7));
  const warp = (x, y) => {
    const dx = x - lx;
    const dy = y - ly;
    const d = Math.hypot(dx, dy);
    if (d >= radius || d === 0) return [x, y];
    const u = d / radius;
    const k = 1 + bulge * (1 - u) * (1 - u);
    return [lx + dx * k, ly + dy * k];
  };
  ctx.save();
  ctx.beginPath();
  ctx.rect(x0, y0, x1 - x0, y1 - y0);
  ctx.clip();
  ctx.globalCompositeOperation = 'lighter';
  ctx.strokeStyle = rgba(color, alpha);
  ctx.lineWidth = 1.4;
  ctx.beginPath();
  const step = 24;
  for (let x = x0 - cell; x <= x1 + cell; x += cell) {
    for (let y = y0 - cell; y <= y1 + cell; y += step) {
      const [px, py] = warp(x, y);
      if (y === y0 - cell) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
  }
  for (let y = y0 - cell; y <= y1 + cell; y += cell) {
    for (let x = x0 - cell; x <= x1 + cell; x += step) {
      const [px, py] = warp(x, y);
      if (x === x0 - cell) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
  }
  ctx.stroke();
  ctx.restore();
}

// Curved alternating wedges: reads as a rotating, breathing vortex.
export function sunburst(ctx, cx, cy, time, o = {}) {
  const { alpha = 0.2, color = P.violet, accent = P.magenta, wedges = 30, radius = 1200, twist = 1.1, spin = 0 } = o;
  if (alpha <= 0) return;
  const base = spin + Math.sin(time * 0.21) * 0.35;
  const curl = twist * (0.8 + 0.2 * Math.sin(time * 0.5));
  const edge = (a) => {
    const pts = [];
    for (let i = 0; i <= 14; i++) {
      const u = i / 14;
      const ang = a + curl * u * u;
      pts.push([cx + Math.cos(ang) * radius * u, cy + Math.sin(ang) * radius * u]);
    }
    return pts;
  };
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  for (let i = 0; i < wedges; i += 2) {
    const a0 = base + (i / wedges) * TAU;
    const a1 = base + ((i + 1) / wedges) * TAU;
    const e0 = edge(a0);
    const e1 = edge(a1).reverse();
    const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, radius);
    g.addColorStop(0, rgba(accent, 0));
    g.addColorStop(0.18, rgba(accent, alpha));
    g.addColorStop(0.6, rgba(color, alpha * 0.6));
    g.addColorStop(1, rgba(color, 0));
    ctx.fillStyle = g;
    ctx.beginPath();
    e0.forEach(([x, y], k) => (k ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
    e1.forEach(([x, y]) => ctx.lineTo(x, y));
    ctx.closePath();
    ctx.fill();
  }
  ctx.restore();
}

// Two line gratings a few degrees apart: wide moiré bands sweep across.
export function gratings(ctx, time, o = {}) {
  const { alpha = 0.12, color = P.cyan, gap = 14, x0 = 0, y0 = 0, x1 = W, y1 = H } = o;
  if (alpha <= 0) return;
  const cx = (x0 + x1) / 2;
  const cy = (y0 + y1) / 2;
  const span = Math.hypot(x1 - x0, y1 - y0);
  ctx.save();
  ctx.beginPath();
  ctx.rect(x0, y0, x1 - x0, y1 - y0);
  ctx.clip();
  ctx.globalCompositeOperation = 'lighter';
  ctx.lineWidth = 1.2;
  for (let pass = 0; pass < 2; pass++) {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(0.5 + (pass ? 0.045 + Math.sin(time * 0.25) * 0.03 : 0));
    ctx.strokeStyle = rgba(pass ? color : P.violet, alpha);
    ctx.beginPath();
    for (let v = -span / 2; v <= span / 2; v += gap) {
      ctx.moveTo(-span / 2, v);
      ctx.lineTo(span / 2, v);
    }
    ctx.stroke();
    ctx.restore();
  }
  ctx.restore();
}

// Penrose "impossible" tribar in liquid chrome. Built on a triangular lattice:
// one L-shaped face (an outer strip that bends round a corner into the next
// beam's inner strip) drawn three times, 120 degrees apart.
export function penrose(ctx, chrome, cx, cy, size, time = 0) {
  const N = 8;
  const u = size / N;
  const k = Math.sqrt(3);
  const pt = ([i, j]) => [(i + j * 0.5 - N / 2) * u, ((N * k) / 6 - (j * k) / 2) * u];
  const face = [[0, 1], [1, 0], [N - 1, 0], [2, N - 3], [2, N - 4], [N - 3, 1]].map(pt);
  const variants = ['chrome', 'dark', 'holo'];
  ctx.save();
  ctx.translate(cx, cy);
  ctx.rotate(Math.sin(time * 0.4) * 0.1);
  glow(ctx, 0, 0, size * 1.1, P.violet, 0.3);
  ctx.lineJoin = 'round';
  for (let n = 0; n < 3; n++) {
    ctx.save();
    ctx.rotate((n * TAU) / 3);
    ctx.beginPath();
    face.forEach(([x, y], idx) => (idx ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
    ctx.closePath();
    ctx.fillStyle = chrome.pattern(ctx, variants[n], Math.max(0.25, size / 220), 0, 0);
    ctx.fill();
    ctx.strokeStyle = 'rgba(255,255,255,0.6)';
    ctx.lineWidth = Math.max(0.8, size * 0.014);
    ctx.stroke();
    ctx.restore();
  }
  ctx.restore();
}
