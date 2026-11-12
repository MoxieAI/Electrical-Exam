// Frame composer: scene -> HUD -> liquid-chrome scene transition -> bloom ->
// vignette/grain. One Renderer draws any frame of the film on demand.

import { createCanvas } from '@napi-rs/canvas';
import { W, H, FPS, TIMING, P } from './config.js';
import { prog, easeInCubic, easeOutCubic, easeInOutCubic } from './easing.js';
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

  // Scene cuts hide inside a mercury iris: it floods the frame as one scene
  // ends, then opens from the centre onto the next.
  transition(ctx, entry, t, T) {
    const { transition: TR } = TIMING;
    const last = entry.index === this.timeline.scenes.length - 1;
    const closing = last ? 0 : easeInCubic(prog(t, entry.dur - TR, TR));
    const opening = entry.index === 0 ? 1 : easeOutCubic(prog(t, 0, TR));
    if (closing <= 0 && opening >= 1) return;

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
