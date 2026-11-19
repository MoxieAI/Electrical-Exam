// Drawing primitives shared by every scene: liquid-chrome text and shapes,
// neon line work, glass panels, progressive line drawing and small icons.

import { W, H, P, FONT } from './config.js';
import { clamp, lerp, prog, easeOutBack, easeOutCubic, easeInOutCubic } from './easing.js';

export const TAU = Math.PI * 2;

// ---------------------------------------------------------------- utilities

export function rgba(hex, a = 1) {
  const v = parseInt(hex.slice(1), 16);
  return `rgba(${(v >> 16) & 255},${(v >> 8) & 255},${v & 255},${a})`;
}

// Deterministic random stream (mulberry32).
export function rng(seed) {
  let s = seed >>> 0;
  return () => {
    s = (s + 0x6d2b79f5) | 0;
    let t = Math.imul(s ^ (s >>> 15), 1 | s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// Stateless hash in 0..1, for per-frame flicker that must not accumulate.
export function hash(n) {
  const s = Math.sin(n * 127.1 + 311.7) * 43758.5453;
  return s - Math.floor(s);
}

export const font = (weight, size, family = FONT.sans) => `${weight} ${size}px ${family}`;

export function money(v) {
  const n = Math.round(Math.abs(v)).toLocaleString('en-US');
  return `${v < 0 ? '−' : ''}$${n}`;
}

// Run `fn` inside a camera looking at world point (cam.x, cam.y), which lands
// on screen at (cam.screenX, cam.screenY) — the frame centre by default.
export function withCamera(ctx, cam, fn) {
  ctx.save();
  ctx.translate(cam.screenX ?? W / 2, cam.screenY ?? H / 2);
  ctx.scale(cam.zoom ?? 1, cam.zoom ?? 1);
  ctx.translate(-cam.x, -cam.y);
  fn();
  ctx.restore();
}

// ------------------------------------------------------------------- paths

export function roundRect(ctx, x, y, w, h, r) {
  const k = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + k, y);
  ctx.lineTo(x + w - k, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + k);
  ctx.lineTo(x + w, y + h - k);
  ctx.quadraticCurveTo(x + w, y + h, x + w - k, y + h);
  ctx.lineTo(x + k, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - k);
  ctx.lineTo(x, y + k);
  ctx.quadraticCurveTo(x, y, x + k, y);
  ctx.closePath();
}

export function tracePoly(ctx, pts, close = false) {
  ctx.beginPath();
  for (let i = 0; i < pts.length; i++) {
    if (i === 0) ctx.moveTo(pts[i][0], pts[i][1]);
    else ctx.lineTo(pts[i][0], pts[i][1]);
  }
  if (close) ctx.closePath();
}

export function polyLength(pts) {
  let len = 0;
  for (let i = 1; i < pts.length; i++) {
    len += Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]);
  }
  return len;
}

// The leading fraction `p` of a polyline, for draw-on animation.
export function partial(pts, p) {
  if (p >= 1) return pts;
  if (p <= 0) return [pts[0]];
  const target = polyLength(pts) * p;
  const out = [pts[0]];
  let acc = 0;
  for (let i = 1; i < pts.length; i++) {
    const seg = Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]);
    if (acc + seg >= target) {
      const u = seg === 0 ? 0 : (target - acc) / seg;
      out.push([lerp(pts[i - 1][0], pts[i][0], u), lerp(pts[i - 1][1], pts[i][1], u)]);
      return out;
    }
    out.push(pts[i]);
    acc += seg;
  }
  return out;
}

// Point at fraction `p` along a polyline.
export function pointAt(pts, p) {
  const cut = partial(pts, clamp(p));
  return cut[cut.length - 1];
}

export function quadPoints(x0, y0, cx, cy, x1, y1, n = 24) {
  const pts = [];
  for (let i = 0; i <= n; i++) {
    const u = i / n;
    const a = (1 - u) * (1 - u);
    const b = 2 * (1 - u) * u;
    const c = u * u;
    pts.push([a * x0 + b * cx + c * x1, a * y0 + b * cy + c * y1]);
  }
  return pts;
}

export function arcPoints(cx, cy, r, a0, a1, n = 32) {
  const pts = [];
  for (let i = 0; i <= n; i++) {
    const a = lerp(a0, a1, i / n);
    pts.push([cx + Math.cos(a) * r, cy + Math.sin(a) * r]);
  }
  return pts;
}

// Organic closed outline that never stops moving: the liquid in liquid chrome.
export function blobPath(ctx, cx, cy, r, time, o = {}) {
  const { wobble = 0.07, lobes = 5, seed = 0, speed = 1, points = 80, sx = 1, sy = 1, append = false } = o;
  if (!append) ctx.beginPath();
  for (let i = 0; i <= points; i++) {
    const a = (i / points) * TAU;
    const k =
      1 +
      wobble *
        (0.55 * Math.sin(a * lobes + time * 1.3 * speed + seed) +
          0.35 * Math.sin(a * (lobes + 2) - time * 0.9 * speed + seed * 2.1) +
          0.3 * Math.sin(a * 2 + time * 0.6 * speed + seed * 0.7));
    const x = cx + Math.cos(a) * r * k * sx;
    const y = cy + Math.sin(a) * r * k * sy;
    if (i === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  ctx.closePath();
}

// -------------------------------------------------------------------- glow

export function glow(ctx, x, y, r, color, alpha = 0.5) {
  if (alpha <= 0 || r <= 0) return;
  const g = ctx.createRadialGradient(x, y, 0, x, y, r);
  g.addColorStop(0, rgba(color, alpha));
  g.addColorStop(0.35, rgba(color, alpha * 0.35));
  g.addColorStop(1, rgba(color, 0));
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  ctx.fillStyle = g;
  ctx.fillRect(x - r, y - r, r * 2, r * 2);
  ctx.restore();
}

// Neon line: additive halo passes under a bright core.
export function neon(ctx, pts, color, width = 3, o = {}) {
  const { alpha = 1, close = false, halo = 1, core = '#FFFFFF', coreAlpha = 0.85 } = o;
  if (pts.length < 2 || alpha <= 0) return;
  ctx.save();
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  ctx.globalCompositeOperation = 'lighter';
  tracePoly(ctx, pts, close);
  ctx.strokeStyle = rgba(color, 0.1 * alpha * halo);
  ctx.lineWidth = width * 7;
  ctx.stroke();
  ctx.strokeStyle = rgba(color, 0.22 * alpha * halo);
  ctx.lineWidth = width * 3.2;
  ctx.stroke();
  ctx.globalCompositeOperation = 'source-over';
  ctx.strokeStyle = rgba(color, alpha);
  ctx.lineWidth = width;
  ctx.stroke();
  if (coreAlpha > 0) {
    ctx.strokeStyle = rgba(core, coreAlpha * alpha);
    ctx.lineWidth = Math.max(0.8, width * 0.34);
    ctx.stroke();
  }
  ctx.restore();
}

// Draw-on neon line: only the leading fraction `p` is visible.
export function neonDraw(ctx, pts, p, color, width = 3, o = {}) {
  if (p <= 0) return;
  neon(ctx, partial(pts, p), color, width, o);
}

// ----------------------------------------------------------- chrome shapes

// Polished tube along a polyline (conduit, wire, rails).
export function tube(ctx, chrome, pts, width, o = {}) {
  const { variant = 'chrome', texScale = Math.max(1, width / 12), alpha = 1, cap = 'round', glowColor = null } = o;
  if (pts.length < 2 || alpha <= 0) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  ctx.lineCap = cap;
  ctx.lineJoin = 'round';
  if (glowColor) {
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    tracePoly(ctx, pts);
    ctx.strokeStyle = rgba(glowColor, 0.16);
    ctx.lineWidth = width * 3.4;
    ctx.stroke();
    ctx.restore();
  }
  tracePoly(ctx, pts);
  ctx.strokeStyle = 'rgba(2,2,10,0.9)';
  ctx.lineWidth = width + 4;
  ctx.stroke();
  ctx.strokeStyle = chrome.pattern(ctx, variant, texScale);
  ctx.lineWidth = width;
  ctx.stroke();
  // Specular streak riding the upper-left shoulder of the tube.
  ctx.translate(-width * 0.2, -width * 0.2);
  tracePoly(ctx, pts);
  ctx.strokeStyle = 'rgba(255,255,255,0.5)';
  ctx.lineWidth = Math.max(1, width * 0.18);
  ctx.stroke();
  ctx.restore();
}

// Wobbling mercury drop.
export function chromeBlob(ctx, chrome, cx, cy, r, time, o = {}) {
  const { variant = 'chrome', rim = 'holo', glowColor = P.violet, glowAlpha = 0.35, alpha = 1 } = o;
  if (r <= 0 || alpha <= 0) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  if (glowColor) glow(ctx, cx, cy, r * 2.1, glowColor, glowAlpha);
  blobPath(ctx, cx, cy, r, time, o);
  ctx.fillStyle = chrome.pattern(ctx, variant, o.texScale ?? Math.max(0.6, r / 70), cx, cy);
  ctx.fill();
  const g = ctx.createRadialGradient(cx - r * 0.35, cy - r * 0.42, r * 0.04, cx, cy, r * 1.15);
  g.addColorStop(0, 'rgba(255,255,255,0.6)');
  g.addColorStop(0.32, 'rgba(255,255,255,0)');
  g.addColorStop(0.74, 'rgba(6,4,24,0.2)');
  g.addColorStop(1, 'rgba(6,4,24,0.78)');
  ctx.fillStyle = g;
  ctx.fill();
  if (rim) {
    ctx.strokeStyle = chrome.pattern(ctx, rim, Math.max(0.4, r / 200), cx, cy);
    ctx.lineWidth = Math.max(1.5, r * 0.028);
    ctx.stroke();
  }
  ctx.restore();
}

// Smoked-glass panel with a liquid chrome edge.
export function glass(ctx, chrome, x, y, w, h, o = {}) {
  const {
    r = 18,
    fill = 'rgba(8,6,24,0.8)',
    border = 'chrome',
    borderWidth = 2,
    alpha = 1,
    glowColor = null,
    glowAlpha = 0.25,
    tint = null,
  } = o;
  if (alpha <= 0) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  if (glowColor) glow(ctx, x + w / 2, y + h / 2, Math.max(w, h) * 0.75, glowColor, glowAlpha);
  roundRect(ctx, x, y, w, h, r);
  ctx.fillStyle = fill;
  ctx.fill();
  const g = ctx.createLinearGradient(0, y, 0, y + h);
  g.addColorStop(0, tint ? rgba(tint, 0.2) : 'rgba(150,160,255,0.14)');
  g.addColorStop(0.35, 'rgba(255,255,255,0)');
  g.addColorStop(1, 'rgba(0,0,0,0.25)');
  ctx.fillStyle = g;
  ctx.fill();
  if (border && borderWidth > 0) {
    // Polished bezel: a fixed light-to-shadow sweep reads cleaner than flowing
    // texture on a hairline.
    const b = ctx.createLinearGradient(x, y, x + w, y + h);
    const [hi, mid, lo] = BEZEL[border] || BEZEL.chrome;
    b.addColorStop(0, hi);
    b.addColorStop(0.3, mid);
    b.addColorStop(0.55, lo);
    b.addColorStop(0.8, mid);
    b.addColorStop(1, hi);
    ctx.strokeStyle = b;
    ctx.lineWidth = borderWidth;
    ctx.stroke();
  }
  ctx.restore();
}

const BEZEL = {
  chrome: ['rgba(244,246,255,0.95)', 'rgba(124,132,166,0.7)', 'rgba(40,44,80,0.9)'],
  holo: ['rgba(0,229,255,0.95)', 'rgba(138,92,255,0.8)', 'rgba(255,61,242,0.9)'],
  red: ['rgba(255,170,190,0.95)', 'rgba(255,42,84,0.85)', 'rgba(90,10,36,0.9)'],
  cyan: ['rgba(200,250,255,0.95)', 'rgba(0,229,255,0.8)', 'rgba(4,70,96,0.9)'],
  green: ['rgba(210,255,240,0.95)', 'rgba(61,255,176,0.8)', 'rgba(8,90,64,0.9)'],
  gold: ['rgba(255,246,200,0.95)', 'rgba(255,214,0,0.85)', 'rgba(110,74,0,0.9)'],
};

// -------------------------------------------------------------------- text

// Flat UI text.
export function label(ctx, text, x, y, o = {}) {
  const {
    size = 24,
    weight = 500,
    family = FONT.sans,
    color = P.white,
    align = 'left',
    baseline = 'alphabetic',
    alpha = 1,
    spacing = 0,
    glowColor = null,
    glowBlur = 14,
  } = o;
  if (alpha <= 0 || !text) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  ctx.font = font(weight, size, family);
  ctx.textAlign = align;
  ctx.textBaseline = baseline;
  ctx.letterSpacing = `${spacing}px`;
  if (glowColor) {
    ctx.shadowColor = rgba(glowColor, 0.9);
    ctx.shadowBlur = glowBlur;
  }
  ctx.fillStyle = color;
  ctx.fillText(text, x, y);
  ctx.restore();
}

export function textWidth(ctx, text, o = {}) {
  const { size = 24, weight = 500, family = FONT.sans, spacing = 0 } = o;
  ctx.save();
  ctx.font = font(weight, size, family);
  ctx.letterSpacing = `${spacing}px`;
  const w = ctx.measureText(text).width;
  ctx.restore();
  return w;
}

// Mirror-metal lettering: halo, extruded shadow, flowing chrome fill, a fixed
// sky-to-ground sheen that keeps it legible, and a hairline rim light.
export function chromeText(ctx, chrome, text, x, y, o = {}) {
  const {
    size = 96,
    weight = 900,
    family = FONT.display,
    variant = 'chrome',
    align = 'center',
    alpha = 1,
    glowColor = P.cyan,
    glowAlpha = 0.55,
    spacing = 0,
    depth = 3,
  } = o;
  if (alpha <= 0 || !text) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  ctx.font = font(weight, size, family);
  ctx.textAlign = align;
  ctx.textBaseline = 'alphabetic';
  ctx.letterSpacing = `${spacing}px`;
  ctx.lineJoin = 'round';

  if (glowColor && glowAlpha > 0) {
    ctx.save();
    ctx.shadowColor = rgba(glowColor, glowAlpha);
    ctx.shadowBlur = Math.max(10, size * 0.3);
    ctx.fillStyle = '#05040C';
    ctx.fillText(text, x, y);
    ctx.restore();
  }
  ctx.fillStyle = 'rgba(3,2,10,0.92)';
  for (let i = depth; i >= 1; i--) ctx.fillText(text, x + i * size * 0.011, y + i * size * 0.015);

  // Rim light goes under the fill, so only its outer half survives. (Stroking
  // on top would expose the overlapping contours inside variable-font glyphs.)
  ctx.strokeStyle = 'rgba(255,255,255,0.85)';
  ctx.lineWidth = Math.max(1.5, size * 0.028);
  ctx.strokeText(text, x, y);

  ctx.fillStyle = chrome.pattern(ctx, variant, o.texScale ?? Math.max(0.9, size / 48), x, y);
  ctx.fillText(text, x, y);

  const g = ctx.createLinearGradient(0, y - size * 0.76, 0, y + size * 0.06);
  g.addColorStop(0, 'rgba(255,255,255,0.62)');
  g.addColorStop(0.42, 'rgba(255,255,255,0.08)');
  g.addColorStop(0.5, 'rgba(6,4,30,0.42)');
  g.addColorStop(0.6, 'rgba(6,4,30,0.04)');
  g.addColorStop(1, 'rgba(255,255,255,0.25)');
  ctx.fillStyle = g;
  ctx.fillText(text, x, y);
  ctx.restore();
}

// Kinetic typography: each glyph overshoots into place on its own delay.
// `t` is seconds since the line was triggered.
export function kinetic(ctx, chrome, text, x, y, t, o = {}) {
  const { size = 96, weight = 900, family = FONT.display, align = 'center', stagger = 0.035, dur = 0.5, spacing = 0, alpha = 1 } = o;
  if (t <= 0 || alpha <= 0) return;
  ctx.save();
  ctx.font = font(weight, size, family);
  ctx.letterSpacing = `${spacing}px`;
  const total = ctx.measureText(text).width;
  const left = align === 'center' ? x - total / 2 : align === 'right' ? x - total : x;
  const settled = t > text.length * stagger + dur;
  if (settled) {
    ctx.restore();
    chromeText(ctx, chrome, text, left, y, { ...o, align: 'left', alpha });
    return;
  }
  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    if (ch === ' ') continue;
    const p = prog(t, i * stagger, dur);
    if (p <= 0) continue;
    const e = easeOutBack(p);
    const cx = left + ctx.measureText(text.slice(0, i)).width;
    const w = ctx.measureText(ch).width;
    ctx.save();
    ctx.translate(cx + w / 2, y - size * 0.35 + (1 - e) * size * 0.55);
    ctx.scale(0.4 + 0.6 * e, 0.4 + 0.6 * e);
    ctx.rotate((1 - e) * -0.25);
    chromeText(ctx, chrome, ch, -w / 2, size * 0.35, { ...o, align: 'left', alpha: alpha * easeOutCubic(prog(p, 0, 0.5)) });
    ctx.restore();
  }
  ctx.restore();
}

// Typewriter reveal for technical read-outs.
export const typed = (text, p) => text.slice(0, Math.round(text.length * clamp(p)));

// Pill-shaped tag with mono text. Returns its width.
export function chip(ctx, chrome, text, x, y, o = {}) {
  const {
    size = 20,
    color = P.yellow,
    align = 'left',
    alpha = 1,
    padX = 16,
    h = size * 2,
    border = 'chrome',
    fill = 'rgba(8,6,24,0.86)',
    weight = 700,
    scale = 1,
  } = o;
  if (alpha <= 0) return 0;
  const tw = textWidth(ctx, text, { size, weight, family: FONT.mono, spacing: 1 });
  const w = tw + padX * 2;
  const left = align === 'center' ? x - w / 2 : align === 'right' ? x - w : x;
  ctx.save();
  ctx.translate(left + w / 2, y);
  ctx.scale(scale, scale);
  glass(ctx, chrome, -w / 2, -h / 2, w, h, { r: h / 2, border, borderWidth: 1.6, alpha, fill });
  label(ctx, text, -tw / 2, size * 0.34, { size, weight, family: FONT.mono, color, alpha, spacing: 1 });
  ctx.restore();
  return w;
}

// -------------------------------------------------------------------- marks

export function checkMark(ctx, x, y, size, p, color = P.green, width = size * 0.16) {
  if (p <= 0) return;
  const pts = [
    [x - size * 0.5, y + size * 0.02],
    [x - size * 0.14, y + size * 0.38],
    [x + size * 0.52, y - size * 0.38],
  ];
  neonDraw(ctx, pts, easeInOutCubic(clamp(p)), color, width);
}

export function crossMark(ctx, x, y, size, p, color = P.red, width = size * 0.16) {
  if (p <= 0) return;
  const h = size * 0.42;
  neonDraw(ctx, [[x - h, y - h], [x + h, y + h]], easeInOutCubic(prog(p, 0, 0.5)), color, width);
  neonDraw(ctx, [[x + h, y - h], [x - h, y + h]], easeInOutCubic(prog(p, 0.5, 0.5)), color, width);
}

// Badge that stamps in: ring plus check or cross.
export function verdict(ctx, x, y, size, t, ok = true) {
  if (t <= 0) return;
  const color = ok ? P.green : P.red;
  const e = easeOutBack(prog(t, 0, 0.45));
  ctx.save();
  ctx.translate(x, y);
  ctx.scale(e, e);
  glow(ctx, 0, 0, size * 1.6, color, 0.35);
  ctx.beginPath();
  ctx.arc(0, 0, size * 0.62, 0, TAU);
  ctx.fillStyle = 'rgba(5,4,16,0.9)';
  ctx.fill();
  ctx.strokeStyle = rgba(color, 0.9);
  ctx.lineWidth = Math.max(2, size * 0.08);
  ctx.stroke();
  if (ok) checkMark(ctx, 0, 0, size * 0.7, prog(t, 0.15, 0.35), color, size * 0.13);
  else crossMark(ctx, 0, 0, size * 0.72, prog(t, 0.15, 0.35), color, size * 0.13);
  ctx.restore();
}

// Jagged discharge between two points; re-seeds a few times a second.
export function lightning(ctx, x0, y0, x1, y1, seed, color = P.cyan, width = 2.5, alpha = 1) {
  const r = rng(seed);
  const pts = [[x0, y0]];
  const n = 9;
  const dx = x1 - x0;
  const dy = y1 - y0;
  const len = Math.hypot(dx, dy) || 1;
  for (let i = 1; i < n; i++) {
    const u = i / n;
    const off = (r() - 0.5) * len * 0.28 * Math.sin(u * Math.PI);
    pts.push([x0 + dx * u + (-dy / len) * off, y0 + dy * u + (dx / len) * off]);
  }
  pts.push([x1, y1]);
  neon(ctx, pts, color, width, { alpha });
}

// Short-lived spark burst. `age` is seconds since ignition.
export function spark(ctx, x, y, age, seed, color = P.yellow, scale = 1) {
  const life = 0.5;
  if (age < 0 || age > life) return;
  const p = age / life;
  const r = rng(seed);
  const out = easeOutCubic(p);
  glow(ctx, x, y, (70 - 40 * p) * scale, color, 0.75 * (1 - p));
  glow(ctx, x, y, 22 * scale, '#FFFFFF', 0.9 * (1 - p));
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  ctx.lineCap = 'round';
  for (let i = 0; i < 12; i++) {
    const a = r() * TAU;
    const reach = (30 + r() * 70) * scale;
    const fall = 60 * p * p * scale; // sparks arc downward as they die
    const x0 = x + Math.cos(a) * reach * out * 0.55;
    const y0 = y + Math.sin(a) * reach * out * 0.55 + fall * 0.6;
    const x1 = x + Math.cos(a) * reach * out;
    const y1 = y + Math.sin(a) * reach * out + fall;
    ctx.strokeStyle = rgba(i % 3 === 0 ? '#FFFFFF' : color, 0.95 * (1 - p));
    ctx.lineWidth = (1 + r() * 2) * scale;
    ctx.beginPath();
    ctx.moveTo(x0, y0);
    ctx.lineTo(x1, y1);
    ctx.stroke();
  }
  ctx.restore();
}

// Lightning-bolt glyph centred on (x, y).
export function boltPath(ctx, x, y, s) {
  const pts = [
    [0.18, -1], [-0.5, 0.12], [-0.06, 0.12], [-0.2, 1], [0.52, -0.2], [0.08, -0.2],
  ];
  ctx.beginPath();
  pts.forEach(([px, py], i) => {
    if (i === 0) ctx.moveTo(x + px * s, y + py * s);
    else ctx.lineTo(x + px * s, y + py * s);
  });
  ctx.closePath();
}

// Electrical earth-ground symbol hanging below (x, y).
export function groundSymbol(ctx, x, y, s, color = P.green, p = 1, width = 3) {
  neonDraw(ctx, [[x, y], [x, y + s * 0.5]], prog(p, 0, 0.3), color, width);
  const bars = [1, 0.64, 0.3];
  bars.forEach((k, i) => {
    const by = y + s * 0.5 + i * s * 0.2;
    neonDraw(ctx, [[x - s * 0.5 * k, by], [x + s * 0.5 * k, by]], prog(p, 0.3 + i * 0.2, 0.3), color, width);
  });
}

// Flickering flame built from three nested teardrops.
export function flame(ctx, x, y, s, time, seed = 0, hot = P.yellow, cool = P.red) {
  const layers = [
    [1, cool, 0.55],
    [0.68, hot, 0.75],
    [0.3, '#FFFFFF', 0.6],
  ];
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  glow(ctx, x, y - s * 0.4, s * 1.6, cool, 0.35);
  for (const [k, color, a] of layers) {
    const sway = Math.sin(time * 9 + seed) * s * 0.1 * k;
    const lick = 1 + 0.16 * Math.sin(time * 13 + seed * 1.7) + 0.1 * Math.sin(time * 21 + seed);
    const hgt = s * 1.5 * k * lick;
    const wid = s * 0.5 * k;
    ctx.beginPath();
    ctx.moveTo(x - wid, y);
    ctx.bezierCurveTo(x - wid * 1.3, y - hgt * 0.5, x - wid * 0.2 + sway, y - hgt * 0.7, x + sway, y - hgt);
    ctx.bezierCurveTo(x + wid * 0.3 + sway, y - hgt * 0.65, x + wid * 1.3, y - hgt * 0.45, x + wid, y);
    ctx.quadraticCurveTo(x, y + wid * 0.7, x - wid, y);
    ctx.fillStyle = rgba(color, a);
    ctx.fill();
  }
  ctx.restore();
}

// Leader line from a callout to the thing it describes, with a ringed anchor.
export function leader(ctx, from, to, p, color = P.cyan) {
  if (p <= 0) return;
  const mid = [from[0], to[1]];
  neonDraw(ctx, [from, mid, to], easeInOutCubic(clamp(p)), color, 2, { coreAlpha: 0.5 });
  if (p > 0.9) {
    const k = easeOutBack(prog(p, 0.9, 0.1));
    ctx.save();
    ctx.strokeStyle = rgba(color, 0.9);
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(to[0], to[1], 9 * k, 0, TAU);
    ctx.stroke();
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.arc(to[0], to[1], 3.5 * k, 0, TAU);
    ctx.fill();
    ctx.restore();
  }
}
