// Frame composer: scene -> HUD -> liquid-chrome scene transition -> bloom ->
// vignette/grain. One Renderer draws any frame of the film on demand.

import { createCanvas } from '@napi-rs/canvas';
import { W, H, FPS, TIMING, P } from './config.js';
import { lerp, prog, easeInCubic, easeOutCubic, easeInOutCubic } from './easing.js';
import { LiquidChrome } from './chrome.js';
import { Cosmos } from './cosmos.js';
import { drawHud } from './hud.js';
import { blobPath, glow } from './gfx.js';
import { sceneAtFrame, hudAt } from './timeline.js';

const IRIS = Math.hypot(W, H) * 0.58;

export class Renderer {
  constructor(timeline) {
    this.timeline = timeline;
    this.canvas = createCanvas(W, H);
    this.ctx = this.canvas.getContext('2d');
    this.chrome = new LiquidChrome();
    this.cosmos = new Cosmos();
    this.bloomA = createCanvas(W / 4, H / 4);
    this.bloomB = createCanvas(W / 4, H / 4);
  }

  // Scene cuts hide inside liquid chrome. A scene's `transition` sets how it
  // is entered: 'iris' (a mercury drop floods the frame and opens from the
  // centre) or 'sweep' (a chrome wave crosses left to right, for cuts
  // between chapters that share one set).
  transition(ctx, entry, t, T) {
    const { transition: TR } = TIMING;
    const scenes = this.timeline.scenes;
    const next = scenes[entry.index + 1];
    const closing = next ? easeInCubic(prog(t, entry.dur - TR, TR)) : 0;
    const opening = entry.index === 0 ? 1 : easeOutCubic(prog(t, 0, TR));
    if (closing <= 0 && opening >= 1) return;
    const kind = closing > 0 ? next.scene.transition : entry.scene.transition;
    if (kind === 'sweep') this.sweep(ctx, closing, opening, T);
    else this.iris(ctx, closing, opening, T);
  }

  sweep(ctx, closing, opening, T) {
    const edge = (base, y) => base + Math.sin(y * 0.011 + T * 2.6) * 34 + Math.sin(y * 0.029 - T * 1.7) * 14;
    const [left, right] = closing > 0
      ? [-400, lerp(-160, W + 160, closing)]
      : [lerp(-160, W + 160, opening), W + 400];
    ctx.save();
    ctx.beginPath();
    for (let y = -20; y <= H + 20; y += 20) {
      const x = edge(left, y);
      if (y === -20) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    for (let y = H + 20; y >= -20; y -= 20) ctx.lineTo(edge(right, y), y);
    ctx.closePath();
    ctx.fillStyle = this.chrome.pattern(ctx, 'chrome', 5.5, Math.sin(T * 0.6) * 300, 0);
    ctx.fill();
    const depth = ctx.createLinearGradient(0, 0, 0, H);
    depth.addColorStop(0, 'rgba(255,255,255,0.22)');
    depth.addColorStop(0.5, 'rgba(10,8,40,0.2)');
    depth.addColorStop(1, 'rgba(4,3,16,0.75)');
    ctx.fillStyle = depth;
    ctx.fill();
    // Iridescent meniscus on whichever edge is on screen.
    for (const base of [left, right]) {
      if (base < -120 || base > W + 120) continue;
      ctx.beginPath();
      for (let y = -20; y <= H + 20; y += 20) {
        const x = edge(base, y);
        if (y === -20) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
      glow(ctx, base, H / 2, 420, P.cyan, 0.25);
      ctx.strokeStyle = this.chrome.pattern(ctx, 'holo', 3, 0, 0);
      ctx.lineWidth = 14;
      ctx.stroke();
      ctx.strokeStyle = 'rgba(255,255,255,0.8)';
      ctx.lineWidth = 2.5;
      ctx.stroke();
    }
    ctx.restore();
  }

  iris(ctx, closing, opening, T) {

    const cx = W / 2;
    const cy = H / 2 - 40;
    const shape = { wobble: 0.085, lobes: 6, points: 160, speed: 2.2 };
    ctx.save();
    if (closing > 0) {
      const r = closing * IRIS * 1.12;
      glow(ctx, cx, cy, r * 1.5, P.cyan, 0.5);
      blobPath(ctx, cx, cy, r, T, shape);
    } else {
      const r = opening * IRIS * 1.12;
      ctx.beginPath();
      ctx.rect(-10, -10, W + 20, H + 20);
      blobPath(ctx, cx, cy, r, T, { ...shape, append: true });
    }
    ctx.fillStyle = this.chrome.pattern(ctx, 'chrome', 5.5, Math.sin(T * 0.6) * 300, 0);
    ctx.fill('evenodd');
    const depth = ctx.createRadialGradient(cx, cy, 0, cx, cy, IRIS * 1.1);
    depth.addColorStop(0, 'rgba(255,255,255,0.3)');
    depth.addColorStop(0.5, 'rgba(10,8,40,0.15)');
    depth.addColorStop(1, 'rgba(4,3,16,0.8)');
    ctx.fillStyle = depth;
    ctx.fill('evenodd');
    // Iridescent meniscus on the moving edge.
    const r = (closing > 0 ? closing : opening) * IRIS * 1.12;
    blobPath(ctx, cx, cy, r, T, shape);
    ctx.strokeStyle = this.chrome.pattern(ctx, 'holo', 3, 0, 0);
    ctx.lineWidth = 14;
    ctx.stroke();
    ctx.strokeStyle = 'rgba(255,255,255,0.8)';
    ctx.lineWidth = 2.5;
    ctx.stroke();
    ctx.restore();
  }

  // Cheap bloom: quarter-res copy, squared to isolate highlights, blurred,
  // screened back over the frame.
  bloom(ctx) {
    const a = this.bloomA.getContext('2d');
    const b = this.bloomB.getContext('2d');
    const w = this.bloomA.width;
    const h = this.bloomA.height;
    a.globalCompositeOperation = 'copy';
    a.drawImage(this.canvas, 0, 0, w, h);
    b.globalCompositeOperation = 'copy';
    b.filter = 'none';
    b.drawImage(this.bloomA, 0, 0);
    b.globalCompositeOperation = 'multiply';
    b.drawImage(this.bloomA, 0, 0);
    a.globalCompositeOperation = 'copy';
    a.filter = 'blur(7px)';
    a.drawImage(this.bloomB, 0, 0);
    a.filter = 'none';
    ctx.save();
    ctx.globalCompositeOperation = 'screen';
    ctx.globalAlpha = 0.55;
    ctx.imageSmoothingEnabled = true;
    ctx.drawImage(this.bloomA, 0, 0, W, H);
    ctx.restore();
  }

  render(frame) {
    const { timeline, ctx } = this;
    const T = frame / FPS;
    const entry = sceneAtFrame(timeline, frame);
    const t = (frame - entry.startFrame) / FPS;

    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.globalAlpha = 1;
    ctx.globalCompositeOperation = 'source-over';
    ctx.filter = 'none';
    ctx.shadowBlur = 0;

    this.chrome.update(T);
    entry.scene.draw(ctx, {
      t, dur: entry.dur, T, frame, c: entry.cue, chrome: this.chrome, cosmos: this.cosmos,
    });

    drawHud(ctx, this.chrome, {
      T, frame, ...hudAt(timeline, T),
      sceneIndex: entry.index,
      sceneCount: timeline.scenes.length,
      sceneName: entry.scene.name,
      intro: prog(T, 0.25, 0.9),
    });

    this.transition(ctx, entry, t, T);
    this.bloom(ctx);
    this.cosmos.finish(ctx, frame);

    // Fade up from black at the head, down to black at the tail.
    const head = 1 - easeInOutCubic(prog(T, 0, 0.6));
    const tail = easeInOutCubic(prog(T, timeline.duration - TIMING.finalFade, TIMING.finalFade - 1 / FPS));
    const dark = Math.max(head, tail);
    if (dark > 0) {
      ctx.fillStyle = `rgba(0,0,0,${dark})`;
      ctx.fillRect(0, 0, W, H);
    }
    return this.canvas;
  }
}
