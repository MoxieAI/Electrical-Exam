// Persistent heads-up display: a chrome timeline rail scrubbing 1881 -> 2026+
// with a mercury playhead, plus the active NEC reference in monospace.

import { W, H, P, FONT } from './config.js';
import { clamp, lerp, prog, easeOutBack, easeOutCubic } from './easing.js';
import { rgba, glow, label, glass, chromeBlob, textWidth, hash, TAU } from './gfx.js';
import { penrose } from './cosmos.js';

const Y0 = 966;
const RAIL = { x0: 560, x1: 1392, y: 1032 };
const YEAR_MIN = 1881;
const YEAR_MAX = 2026;
const MILESTONES = [1881, 1897, 1911, 1971, 1999, 2026];
const SCRAMBLE = '0123456789ABCDEF.#/';

const yearX = (year) => lerp(RAIL.x0, RAIL.x1, clamp((year - YEAR_MIN) / (YEAR_MAX - YEAR_MIN)));
const yearText = (year) => (year >= 2025.5 ? '2026+' : String(Math.round(year)));

// Text that decodes from noise into `text` over the first half second.
function decode(text, age, frame) {
  if (age >= 0.55) return text;
  let out = '';
  for (let i = 0; i < text.length; i++) {
    const settleAt = (i / text.length) * 0.45;
    if (text[i] === ' ' || age > settleAt) out += text[i];
    else out += SCRAMBLE[(hash(i * 7.3 + frame * 1.7) * SCRAMBLE.length) | 0];
  }
  return out;
}

export function drawHud(ctx, chrome, s) {
  const { T, frame, year, code, sub, codeAge, sceneIndex, sceneCount, sceneName, intro } = s;
  const a = easeOutCubic(clamp(intro));
  if (a <= 0) return;
  ctx.save();
  ctx.globalAlpha = a;
  ctx.translate(0, (1 - a) * 60);

  // Smoked band.
  const band = ctx.createLinearGradient(0, Y0 - 50, 0, H);
  band.addColorStop(0, 'rgba(3,2,10,0)');
  band.addColorStop(0.32, 'rgba(3,2,10,0.82)');
  band.addColorStop(1, 'rgba(3,2,10,0.96)');
  ctx.fillStyle = band;
  ctx.fillRect(0, Y0 - 50, W, H - Y0 + 50);

  // Liquid chrome hairline across the top edge.
  ctx.fillStyle = chrome.pattern(ctx, 'holo', 3.2, Math.sin(T * 0.35) * 260, 0);
  ctx.globalAlpha = a * 0.9;
  ctx.fillRect(0, Y0 - 1, W, 2.5);
  ctx.globalAlpha = a;

  // ---- identity block
  penrose(ctx, chrome, 78, 1024, 54, T);
  label(ctx, 'NFPA 70 // NEC', 124, 1018, { family: FONT.mono, weight: 800, size: 21, color: P.white, spacing: 1.5 });
  label(ctx, `SCENE ${String(sceneIndex + 1).padStart(2, '0')}/${String(sceneCount).padStart(2, '0')}`, 124, 1044, {
    family: FONT.mono, weight: 700, size: 13, color: P.cyan, spacing: 1.5,
  });
  label(ctx, sceneName, 228, 1044, { family: FONT.mono, weight: 500, size: 13, color: P.steel, spacing: 1 });

  // ---- timeline rail
  const px = yearX(year);
  ctx.save();
  ctx.lineCap = 'round';
  ctx.strokeStyle = 'rgba(124,132,166,0.35)';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(RAIL.x0, RAIL.y);
  ctx.lineTo(RAIL.x1, RAIL.y);
  ctx.stroke();
  // One tick per three-year code cycle.
  for (let y = YEAR_MIN; y <= YEAR_MAX; y += 3) {
    const x = yearX(y);
    const passed = x <= px;
    ctx.strokeStyle = passed ? 'rgba(200,220,255,0.75)' : 'rgba(124,132,166,0.4)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(x, RAIL.y - 5);
    ctx.lineTo(x, RAIL.y + 5);
    ctx.stroke();
  }
  // Energised span.
  const lit = ctx.createLinearGradient(RAIL.x0, 0, RAIL.x1, 0);
  lit.addColorStop(0, P.cyan);
  lit.addColorStop(0.5, P.violet);
  lit.addColorStop(0.85, P.magenta);
  lit.addColorStop(1, P.yellow);
  ctx.globalCompositeOperation = 'lighter';
  ctx.strokeStyle = lit;
  ctx.globalAlpha = a * 0.25;
  ctx.lineWidth = 12;
  ctx.beginPath();
  ctx.moveTo(RAIL.x0, RAIL.y);
  ctx.lineTo(px, RAIL.y);
  ctx.stroke();
  ctx.globalAlpha = a;
  ctx.lineWidth = 3.5;
  ctx.stroke();
  ctx.restore();

  for (const m of MILESTONES) {
    const x = yearX(m);
    const reached = year >= m - 0.5;
    ctx.save();
    ctx.translate(x, RAIL.y);
    ctx.rotate(Math.PI / 4);
    ctx.fillStyle = reached ? P.white : 'rgba(124,132,166,0.7)';
    ctx.fillRect(-4.5, -4.5, 9, 9);
    ctx.restore();
    label(ctx, m === 2026 ? '2026+' : String(m), x, RAIL.y + 28, {
      family: FONT.mono, weight: reached ? 700 : 500, size: 13, align: 'center',
      color: reached ? P.silver : P.steel, spacing: 0.5,
    });
  }

  // Mercury playhead and its year read-out.
  glow(ctx, px, RAIL.y, 46, P.cyan, 0.55);
  chromeBlob(ctx, chrome, px, RAIL.y, 12, T * 2.5, { wobble: 0.1, lobes: 3, glowColor: null, texScale: 0.5 });
  const yt = yearText(year);
  const yw = textWidth(ctx, yt, { family: FONT.mono, weight: 800, size: 19, spacing: 1 }) + 22;
  const tagX = clamp(px - yw / 2, RAIL.x0 - 20, RAIL.x1 + 20 - yw);
  glass(ctx, chrome, tagX, RAIL.y - 50, yw, 30, { r: 8, border: 'cyan', borderWidth: 1.4, fill: 'rgba(4,10,26,0.92)' });
  label(ctx, yt, tagX + yw / 2, RAIL.y - 29, {
    family: FONT.mono, weight: 800, size: 19, align: 'center', color: P.cyan, spacing: 1,
  });

  // ---- active code reference
  const flash = 1 - easeOutCubic(prog(codeAge, 0, 0.7));
  const pop = 1 + 0.06 * (1 - easeOutBack(prog(codeAge, 0, 0.5)));
  const bx = 1438;
  const bw = 440;
  ctx.save();
  ctx.translate(bx + bw / 2, 1022);
  ctx.scale(pop, pop);
  glass(ctx, chrome, -bw / 2, -40, bw, 82, {
    r: 14, border: flash > 0.05 ? 'gold' : 'chrome', borderWidth: 1.8 + flash * 1.6,
    fill: 'rgba(6,5,20,0.92)', glowColor: P.yellow, glowAlpha: 0.1 + flash * 0.35,
  });
  label(ctx, '▸ ACTIVE CODE REF', -bw / 2 + 20, -17, {
    family: FONT.mono, weight: 700, size: 12, color: P.steel, spacing: 2,
  });
  label(ctx, decode(code, codeAge, frame), -bw / 2 + 20, 14, {
    family: FONT.mono, weight: 800, size: 30, color: P.yellow, spacing: 1.5,
    glowColor: P.yellow, glowBlur: 10 + flash * 22,
  });
  label(ctx, decode(sub, codeAge - 0.12, frame + 9), -bw / 2 + 20, 33, {
    family: FONT.mono, weight: 500, size: 12.5, color: P.cyan, spacing: 1,
  });
  // Live indicator.
  const blink = 0.55 + 0.45 * Math.sin(T * 5);
  glow(ctx, bw / 2 - 26, -21, 16, P.red, 0.5 * blink);
  ctx.fillStyle = rgba(P.red, 0.5 + 0.5 * blink);
  ctx.beginPath();
  ctx.arc(bw / 2 - 26, -21, 4.5, 0, TAU);
  ctx.fill();
  ctx.restore();

  ctx.restore();
}
