// Thin wrappers around the ffmpeg / ffprobe binaries.

import { spawn } from 'node:child_process';

export const FFMPEG = process.env.FFMPEG_PATH || 'ffmpeg';
export const FFPROBE = process.env.FFPROBE_PATH || 'ffprobe';

// Run a command to completion, resolving with its stdout.
export function run(cmd, args) {
  return new Promise((resolve, reject) => {
    const child = spawn(cmd, args, { stdio: ['ignore', 'pipe', 'pipe'] });
    let stdout = '';
    let stderr = '';
    child.stdout.on('data', (d) => (stdout += d));
    child.stderr.on('data', (d) => (stderr = (stderr + d).slice(-6000)));
    child.on('error', (err) => {
      reject(
        err.code === 'ENOENT'
          ? new Error(`"${cmd}" was not found. Install FFmpeg (it provides ffmpeg and ffprobe) and make sure it is on PATH.`)
          : err,
      );
    });
    child.on('close', (code) => {
      if (code === 0) resolve(stdout);
      else reject(new Error(`${cmd} exited with code ${code}\n${stderr.trim()}`));
    });
  });
}

// Like run(), but resolves with what the tool printed on stderr (where FFmpeg
// filters such as silencedetect report).
export function runCapture(cmd, args) {
  return new Promise((resolve, reject) => {
    const child = spawn(cmd, args, { stdio: ['ignore', 'ignore', 'pipe'] });
    let stderr = '';
    child.stderr.on('data', (d) => (stderr += d));
    child.on('error', reject);
    child.on('close', (code) => {
      if (code === 0) resolve(stderr);
      else reject(new Error(`${cmd} exited with code ${code}\n${stderr.slice(-2000).trim()}`));
    });
  });
}

export async function assertTools() {
  await run(FFMPEG, ['-version']);
  await run(FFPROBE, ['-version']);
}

// Exact duration of a media file in seconds, as ffprobe measures it.
export async function probeDuration(file) {
  const out = await run(FFPROBE, [
    '-v', 'error', '-show_entries', 'format=duration', '-of', 'default=noprint_wrappers=1:nokey=1', file,
  ]);
  const seconds = parseFloat(out.trim());
  if (!Number.isFinite(seconds) || seconds <= 0) throw new Error(`ffprobe could not read a duration from ${file}`);
  return seconds;
}

export async function probeStreams(file) {
  const out = await run(FFPROBE, [
    '-v', 'error', '-show_entries',
    'stream=codec_type,codec_name,width,height,r_frame_rate,pix_fmt,sample_rate,channels,nb_frames:format=duration,size',
    '-of', 'json', file,
  ]);
  return JSON.parse(out);
}

// Long-running encoder fed through stdin. Returns { write(buffer), finish() }.
export function openEncoder(args) {
  const child = spawn(FFMPEG, args, { stdio: ['pipe', 'ignore', 'pipe'] });
  let stderr = '';
  let failure = null;
  child.stderr.on('data', (d) => (stderr = (stderr + d).slice(-6000)));
  child.stdin.on('error', (err) => (failure = failure || err));
  const done = new Promise((resolve, reject) => {
    child.on('error', reject);
    child.on('close', (code) => {
      if (code === 0) resolve();
      else reject(new Error(`ffmpeg exited with code ${code}\n${stderr.trim()}`));
    });
  });
  // Surface encoder crashes on the next write instead of as an unhandled rejection.
  done.catch((err) => (failure = err));
  return {
    write(buffer) {
      if (failure) return Promise.reject(failure);
      return new Promise((resolve, reject) => {
        child.stdin.write(buffer, (err) => (err ? reject(failure || err) : resolve()));
      });
    },
    async finish() {
      child.stdin.end();
      await done;
    },
  };
}
