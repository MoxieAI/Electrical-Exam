// Motion physics. Every animated value in the film runs through one of these
// cubic-bezier curves; nothing moves linearly.

// CSS-style cubic-bezier(x1, y1, x2, y2) solved with Newton-Raphson and a
// bisection fallback, returning an easing function of x in [0, 1].
export function cubicBezier(x1, y1, x2, y2) {
  const cx = 3 * x1;
  const bx = 3 * (x2 - x1) - cx;
  const ax = 1 - cx - bx;
  const cy = 3 * y1;
  const by = 3 * (y2 - y1) - cy;
  const ay = 1 - cy - by;

  const sampleX = (t) => ((ax * t + bx) * t + cx) * t;
  const sampleY = (t) => ((ay * t + by) * t + cy) * t;
  const slopeX = (t) => (3 * ax * t + 2 * bx) * t + cx;

  function solve(x) {
    let t = x;
    for (let i = 0; i < 8; i++) {
      const err = sampleX(t) - x;
      if (Math.abs(err) < 1e-6) return t;
      const d = slopeX(t);
      if (Math.abs(d) < 1e-6) break;
      t -= err / d;
    }
    let lo = 0;
    let hi = 1;
    t = x;
    while (hi - lo > 1e-7) {
      const v = sampleX(t);
      if (Math.abs(v - x) < 1e-6) return t;
      if (x > v) lo = t;
      else hi = t;
      t = (lo + hi) / 2;
    }
    return t;
  }

  return (x) => {
    if (x <= 0) return 0;
    if (x >= 1) return 1;
    return sampleY(solve(x));
  };
}

export const easeInOutCubic = cubicBezier(0.65, 0, 0.35, 1);
export const easeOutBack = cubicBezier(0.34, 1.56, 0.64, 1);
export const easeOutCubic = cubicBezier(0.33, 1, 0.68, 1);
export const easeInCubic = cubicBezier(0.32, 0, 0.67, 0);
export const easeOutExpo = cubicBezier(0.16, 1, 0.3, 1);
export const easeInOutQuart = cubicBezier(0.76, 0, 0.24, 1);

export const clamp = (v, lo = 0, hi = 1) => Math.min(hi, Math.max(lo, v));
export const lerp = (a, b, t) => a + (b - a) * t;

// Progress of `t` through the window [start, start + dur], clamped to 0..1.
export const prog = (t, start, dur) => clamp((t - start) / dur);

// Eased progress through a window.
export const tween = (t, start, dur, ease = easeInOutCubic) => ease(prog(t, start, dur));
