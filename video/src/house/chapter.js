// Chapter framework for the residential walk-through. A chapter is a normal
// scene whose set is the shared house; it supplies camera shots, what to
// light up, code-reference cards, worksheets and its own annotations, and
// this module turns that into a draw() with a consistent layout:
//
//   left  ~1400 px : the house, seen through an eased camera
//   right column   : a stack of code-reference cards, newest at the bottom
//   bottom-left    : optional worksheet (calculations) or inset diagram
//   top-left       : chapter title, docked after a short centred intro

import { W, H, P, FONT } from '../config.js';
import {
  clamp, lerp, prog, tween, easeInOutCubic, easeOutBack, easeOutCubic, easeInCubic, easeInOutQuart,
} from '../easing.js';
import {
  rgba, glow, glass, label, chromeText, kinetic, textWidth, withCamera, verdict, typed, neon, neonDraw, partial,
} from '../gfx.js';
import { moireRings } from '../cosmos.js';
import { drawHouse, zoomKit } from './world.js';

export const VIEW = { sx: 700, sy: 470 }; // where the camera target lands on screen
const CARD_X = 1440;
const CARD_W = 440;
const CARD_TOP = 104;
const TITLE_DOCKED = 1.5; // seconds into a chapter when its title has docked

// Rises at `a`, falls again at `b` (b may be Infinity).
export function win(t, a, b = Infinity, rise = 0.45, fall = 0.5) {
  const up = easeOutCubic(prog(t, a, rise));
  if (!Number.isFinite(b)) return up;
  return up * (1 - easeInCubic(prog(t, b, fall)));
}

// Shots: [{ at, dur, x, y, zoom, sx?, sy? }]. The first is the opening frame;
// each later shot eases in from wherever the camera is when it starts.
export function cameraAt(shots, t) {
  const list = [...shots].sort((a, b) => a.at - b.at);
  const first = list[0];
  const cam = { x: first.x, y: first.y, zoom: first.zoom, sx: first.sx ?? VIEW.sx, sy: first.sy ?? VIEW.sy };
  for (const shot of list.slice(1)) {
    const k = easeInOutQuart(prog(t, shot.at, shot.dur ?? 0.9));
    if (k <= 0) continue;
    cam.x = lerp(cam.x, shot.x, k);
    cam.y = lerp(cam.y, shot.y, k);
    // Zoom eases in log space so push-ins and pull-backs feel even.
    cam.zoom = Math.exp(lerp(Math.log(cam.zoom), Math.log(shot.zoom), k));
    cam.sx = lerp(cam.sx, shot.sx ?? VIEW.sx, k);
    cam.sy = lerp(cam.sy, shot.sy ?? VIEW.sy, k);
  }
  return cam;
}

// World point -> screen point for a camera (for leaders into the house).
export const project = (cam, [x, y]) => [cam.sx + (x - cam.x) * cam.zoom, cam.sy + (y - cam.y) * cam.zoom];

// ------------------------------------------------------------------ cards

const cardHeight = (card, expanded) => lerp(56, 74 + card.lines.length * 27 + 8, expanded);

export function drawCards(ctx, s, cards) {
  const { t, chrome } = s;
  // Nothing stacks up while the chapter title still owns the screen.
  const shown = cards
    .map((c) => ({ ...c, at: Math.max(c.at, TITLE_DOCKED) }))
    .filter((c) => t >= c.at)
    .sort((a, b) => a.at - b.at);
  if (shown.length === 0) return;
  let y = CARD_TOP;
  shown.forEach((card, i) => {
    // A card collapses to its header once three newer cards are up.
    const newer = shown[i + 3];
    const expanded = newer ? 1 - easeInOutCubic(prog(t, newer.at, 0.45)) : 1;
    const h = cardHeight(card, expanded);
    const enter = prog(t, card.at, 0.55);
    const slide = (1 - easeOutBack(enter)) * 120;
    const alpha = easeOutCubic(prog(t, card.at, 0.35));
    const accent = card.accent || P.cyan;
    const age = t - card.at;
    ctx.save();
    ctx.translate(slide, 0);
    ctx.globalAlpha = alpha;
    glass(ctx, chrome, CARD_X, y, CARD_W, h, {
      r: 14, border: card.border || 'chrome', borderWidth: 1.6, fill: 'rgba(6,5,22,0.88)',
      glowColor: accent, glowAlpha: 0.06 + 0.3 * (1 - easeOutCubic(prog(age, 0, 1.2))),
    });
    ctx.fillStyle = accent;
    ctx.fillRect(CARD_X + 1, y + 12, 4, h - 24);
    const numW = textWidth(ctx, card.num, { family: FONT.mono, weight: 800, size: lerp(20, 25, expanded), spacing: 1 });
    label(ctx, card.num, CARD_X + 22, y + lerp(36, 38, expanded), {
      family: FONT.mono, weight: 800, size: lerp(20, 25, expanded), color: P.yellow, spacing: 1, glowColor: P.yellow, glowBlur: 8,
    });
    if (expanded < 0.5) {
      label(ctx, card.title, CARD_X + 36 + numW, y + 35, {
        family: FONT.mono, weight: 700, size: 14, color: P.steel, spacing: 1.5, alpha: 1 - expanded * 2,
      });
    }
    if (expanded > 0.02) {
      ctx.save();
      ctx.globalAlpha *= expanded;
      label(ctx, card.title, CARD_X + 22, y + 64, { family: FONT.display, weight: 700, size: 17, color: P.white, spacing: 1 });
      card.lines.forEach((line, n) => {
        const p = tween(age, 0.25 + n * 0.18, 0.45, easeOutCubic);
        label(ctx, typed(line, p), CARD_X + 22, y + 96 + n * 27, {
          family: FONT.mono, weight: 700, size: 16, color: n === 0 ? accent : P.silver, spacing: 0.5,
        });
      });
      ctx.restore();
    }
    if (card.check !== undefined && expanded > 0.5) {
      verdict(ctx, CARD_X + CARD_W - 40, y + 36, 40, age - 0.7, card.check);
    }
    ctx.restore();
    y += h + 12;
  });
}

// -------------------------------------------------------------- worksheet

// sheet: { x, y, w, title, at, until?, rows: [{ at, l, r?, color?, strong?, rule? }] }
export function drawSheet(ctx, s, sheet) {
  const { t, chrome } = s;
  const appear = easeOutBack(prog(t, sheet.at, 0.55));
  const leave = sheet.until ? easeInCubic(prog(t, sheet.until, 0.4)) : 0;
  if (appear <= 0 || leave >= 1) return;
  const rowH = sheet.rowH || 31;
  const h = 64 + sheet.rows.length * rowH + 12;
  const { x, y, w } = sheet;
  ctx.save();
  ctx.globalAlpha = clamp(appear) * (1 - leave);
  ctx.translate(x + w / 2, y + h / 2);
  ctx.scale(0.92 + 0.08 * appear, 0.92 + 0.08 * appear);
  ctx.translate(-w / 2, -h / 2);
  glass(ctx, chrome, 0, 0, w, h, { r: 16, border: 'cyan', borderWidth: 1.8, fill: 'rgba(4,8,24,0.9)', glowColor: P.cyan, glowAlpha: 0.1 });
  label(ctx, sheet.title, 24, 40, { family: FONT.mono, weight: 800, size: 19, color: P.cyan, spacing: 2 });
  sheet.rows.forEach((row, n) => {
    const age = t - row.at;
    if (age <= 0) return;
    const ry = 64 + n * rowH + rowH * 0.7;
    const color = row.color || (row.strong ? P.yellow : P.white);
    if (row.rule) {
      ctx.fillStyle = rgba(P.cyan, 0.4 * clamp(age * 3));
      ctx.fillRect(24, ry - rowH * 0.78, (w - 48) * easeOutCubic(prog(age, 0, 0.4)), 1.5);
    }
    label(ctx, typed(row.l, tween(age, 0, 0.45, easeOutCubic)), 24, ry, {
      family: FONT.mono, weight: row.strong ? 800 : 600, size: row.strong ? 18 : 17, color: row.strong ? P.white : P.silver, spacing: 0.5,
    });
    if (row.r) {
      const pop = easeOutBack(prog(age, 0.2, 0.45));
      ctx.save();
      ctx.translate(w - 24, ry - 7);
      ctx.scale(pop, pop);
      label(ctx, row.r, 0, 7, {
        family: FONT.mono, weight: 800, size: row.strong ? 24 : 19, align: 'right', color, glowColor: row.strong ? color : null, glowBlur: 12,
      });
      ctx.restore();
    }
  });
  ctx.restore();
}

// ------------------------------------------------------------------ title

function drawTitle(ctx, s, def) {
  const { t, chrome } = s;
  const dock = tween(t, 1.2, 0.65, easeInOutCubic);
  const kicker = `RESIDENTIAL MAP · ${String(def.part).padStart(2, '0')}/09 · ${def.kicker}`;
  if (dock < 1) {
    const veil = (1 - dock) * easeOutCubic(prog(t, 0, 0.3));
    const g = ctx.createRadialGradient(960, 460, 40, 960, 460, 900);
    g.addColorStop(0, `rgba(3,2,12,${0.7 * veil})`);
    g.addColorStop(1, `rgba(3,2,12,${0.25 * veil})`);
    ctx.fillStyle = g;
    ctx.fillRect(0, 0, W, H);
  }
  const size = lerp(80, 36, dock);
  const width = textWidth(ctx, def.title, { family: FONT.display, weight: 900, size });
  const x = lerp(960 - width / 2, 48, dock);
  const y = lerp(486, 78, dock);
  if (dock <= 0) {
    kinetic(ctx, chrome, def.title, 960, y, t - 0.05, { size, glowColor: def.glow || P.cyan, spacing: 1, stagger: 0.025, dur: 0.45 });
  } else {
    chromeText(ctx, chrome, def.title, x, y, { size, align: 'left', glowColor: def.glow || P.cyan, spacing: 1 });
  }
  label(ctx, typed(kicker, tween(t, 0.25, 0.7, easeOutCubic)), lerp(960, 50, dock), lerp(546, 106, dock), {
    family: FONT.mono, weight: 700, size: lerp(20, 14, dock), align: dock < 0.5 ? 'center' : 'left',
    color: P.yellow, spacing: lerp(4, 2, dock), alpha: dock > 0.4 && dock < 0.6 ? 0.3 : 1,
  });
}

// ---------------------------------------------------------------- factory

export function chapter(def) {
  const words = def.transcript.trim().split(/\s+/).length;
  return {
    id: def.id,
    name: def.name,
    transcript: def.transcript,
    cues: def.cues,
    transition: def.transition || 'sweep',
    // For silent previews: roughly the narration's length at the full cut's pace.
    storyboardSeconds: Math.round((words * 0.36 + 0.75) * 10) / 10,
    hud: (c) => ({ years: [], codes: def.codes(c) }),
    draw(ctx, s) {
      const { t, T, cosmos, c } = s;
      const cam = cameraAt(def.shots(c), t);
      cosmos.draw(ctx, T, def.nebula || 'violet', { x: cam.x * 0.25, y: 0 });
      moireRings(ctx, cam.sx, 300, T, { count: 30, spacing: 26, inner: 120, alpha: 0.07, drift: 20, color: P.violet });
      const focus = def.focus ? def.focus(t, c) : {};
      const view = { ...s, cam };
      withCamera(ctx, { x: cam.x, y: cam.y, zoom: cam.zoom, screenX: cam.sx, screenY: cam.sy }, () => {
        drawHouse(ctx, s, cam, focus);
        if (def.world) def.world(ctx, view, focus);
      });
      if (def.overlay) def.overlay(ctx, view);
      if (def.sheets) for (const sheet of def.sheets(c)) drawSheet(ctx, s, sheet);
      if (def.cards) drawCards(ctx, s, def.cards(c));
      drawTitle(ctx, s, def);
    },
  };
}

// ------------------------------------------------- world annotation tools

// Dimension line between two world points with end ticks and a label.
export function dim(ctx, cam, a, b, text, p, color = P.yellow, o = {}) {
  if (p <= 0) return;
  const { k, ts } = zoomKit(cam.zoom);
  const e = easeInOutCubic(clamp(p));
  const dx = b[0] - a[0];
  const dy = b[1] - a[1];
  const len = Math.hypot(dx, dy) || 1;
  const nx = (-dy / len) * 10 * k;
  const ny = (dx / len) * 10 * k;
  const end = [lerp(a[0], b[0], e), lerp(a[1], b[1], e)];
  neon(ctx, [a, end], color, 2 * k, { coreAlpha: 0.5 });
  neon(ctx, [[a[0] - nx, a[1] - ny], [a[0] + nx, a[1] + ny]], color, 2 * k, { coreAlpha: 0.5 });
  if (e >= 0.99) neon(ctx, [[b[0] - nx, b[1] - ny], [b[0] + nx, b[1] + ny]], color, 2 * k, { coreAlpha: 0.5 });
  const lp = easeOutCubic(prog(p, 0.6, 0.4));
  if (lp > 0) {
    const mx = (a[0] + b[0]) / 2 + (o.dx || 0) * ts(1);
    const my = (a[1] + b[1]) / 2 + (o.dy || 0) * ts(1);
    const size = ts(o.size || 17);
    const w = textWidth(ctx, text, { family: FONT.mono, weight: 800, size, spacing: 1 }) + size;
    ctx.save();
    ctx.globalAlpha *= lp;
    ctx.fillStyle = 'rgba(4,3,14,0.85)';
    ctx.fillRect(mx - w / 2, my - size * 0.85, w, size * 1.3);
    ctx.restore();
    label(ctx, text, mx, my + size * 0.3, { family: FONT.mono, weight: 800, size, align: 'center', color, alpha: lp, spacing: 1 });
  }
}

// Pin a short tag to a world point: ring, leader, boxed text.
export function pin(ctx, cam, at, text, p, color = P.cyan, o = {}) {
  if (p <= 0) return;
  const { k, ts } = zoomKit(cam.zoom);
  const { dx = 0, dy = -60, size = 16 } = o;
  const e = easeOutBack(clamp(p));
  const to = [at[0] + dx * ts(1), at[1] + dy * ts(1)];
  ctx.save();
  ctx.strokeStyle = rgba(color, 0.95);
  ctx.lineWidth = 2 * k;
  ctx.beginPath();
  ctx.arc(at[0], at[1], 9 * k * e, 0, Math.PI * 2);
  ctx.stroke();
  ctx.restore();
  neonDraw(ctx, [at, to], easeInOutCubic(clamp(p * 1.6)), color, 1.8 * k, { coreAlpha: 0.4 });
  const lp = easeOutCubic(prog(p, 0.45, 0.55));
  if (lp <= 0) return;
  const fs = ts(size);
  const w = textWidth(ctx, text, { family: FONT.mono, weight: 800, size: fs, spacing: 1 }) + fs * 1.2;
  const bx = o.align === 'right' ? to[0] - w : o.align === 'left' ? to[0] : to[0] - w / 2;
  ctx.save();
  ctx.globalAlpha *= lp;
  ctx.fillStyle = 'rgba(4,3,14,0.9)';
  ctx.fillRect(bx, to[1] - fs * 1.05, w, fs * 1.5);
  ctx.strokeStyle = rgba(color, 0.8);
  ctx.lineWidth = 1.4 * k;
  ctx.strokeRect(bx, to[1] - fs * 1.05, w, fs * 1.5);
  ctx.restore();
  label(ctx, text, bx + w / 2, to[1] + fs * 0.12, { family: FONT.mono, weight: 800, size: fs, align: 'center', color, alpha: lp, spacing: 1 });
}

// Big red cross over a world point.
export function cross(ctx, cam, at, size, p) {
  if (p <= 0) return;
  const { k } = zoomKit(cam.zoom);
  const h = size / 2;
  glow(ctx, at[0], at[1], size, P.red, 0.3 * clamp(p));
  neonDraw(ctx, [[at[0] - h, at[1] - h], [at[0] + h, at[1] + h]], easeInOutCubic(prog(p, 0, 0.5)), P.red, 6 * k);
  neonDraw(ctx, [[at[0] + h, at[1] - h], [at[0] - h, at[1] + h]], easeInOutCubic(prog(p, 0.5, 0.5)), P.red, 6 * k);
}

// Translucent hatched zone with a neon outline.
export function zone(ctx, cam, x0, y0, x1, y1, color, p) {
  if (p <= 0) return;
  const { k } = zoomKit(cam.zoom);
  const e = easeInOutCubic(clamp(p));
  const top = lerp(y1, y0, e);
  ctx.save();
  ctx.fillStyle = rgba(color, 0.12 * e);
  ctx.fillRect(x0, top, x1 - x0, y1 - top);
  ctx.beginPath();
  ctx.rect(x0, top, x1 - x0, y1 - top);
  ctx.clip();
  ctx.strokeStyle = rgba(color, 0.22 * e);
  ctx.lineWidth = 1.4 * k;
  ctx.beginPath();
  for (let d = -(y1 - y0); d < x1 - x0; d += 18 * k) {
    ctx.moveTo(x0 + d, y1);
    ctx.lineTo(x0 + d + (y1 - y0), y0);
  }
  ctx.stroke();
  ctx.restore();
  neon(ctx, [[x0, y1], [x0, top], [x1, top], [x1, y1]], color, 2.2 * k, { alpha: e, coreAlpha: 0.4 });
}

// Draw a polyline on in neon with a bright travelling head.
export function trace(ctx, cam, pts, p, color, width = 4) {
  if (p <= 0) return;
  const { k } = zoomKit(cam.zoom);
  const cut = partial(pts, clamp(p));
  neon(ctx, cut, color, width * k, { coreAlpha: 0.8 });
  const head = cut[cut.length - 1];
  if (p < 1) glow(ctx, head[0], head[1], 60 * k, color, 0.9);
}
