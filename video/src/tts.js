// Voiceover: one Gemini TTS request per scene, saved as WAV.

import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import { GoogleGenAI } from '@google/genai';
import { TTS, buildTtsPrompt } from './config.js';
import { FFMPEG, run } from './ffmpeg.js';

// Wrap raw 16-bit PCM in a RIFF/WAVE header.
export function pcmToWav(pcm, sampleRate, channels = 1) {
  const header = Buffer.alloc(44);
  const byteRate = sampleRate * channels * 2;
  header.write('RIFF', 0);
  header.writeUInt32LE(36 + pcm.length, 4);
  header.write('WAVE', 8);
  header.write('fmt ', 12);
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20); // PCM
  header.writeUInt16LE(channels, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(byteRate, 28);
  header.writeUInt16LE(channels * 2, 32);
  header.writeUInt16LE(16, 34);
  header.write('data', 36);
  header.writeUInt32LE(pcm.length, 40);
  return Buffer.concat([header, pcm]);
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

// One-line reason for a failed request, and how long to wait before retrying.
// Rate-limit responses say when to come back (the free tier allows only a few
// TTS requests a minute), so that delay is honoured instead of guessed.
function describeFailure(err, attempt) {
  const raw = String(err?.message || err);
  let summary = raw.split('\n')[0];
  try {
    const parsed = JSON.parse(raw).error;
    summary = `${parsed.code} ${parsed.status}: ${parsed.message.split('\n')[0]}`;
  } catch {
    // not a JSON API error; keep the first line
  }
  const hinted = /retry(?:Delay"?:\s*"| in )([\d.]+)s/i.exec(raw);
  const waitSeconds = hinted ? parseFloat(hinted[1]) + 1.5 : 2 * 2 ** (attempt - 1);
  return { summary: summary.slice(0, 220), waitSeconds: Math.min(waitSeconds, 90) };
}

async function requestSpeech(ai, prompt) {
  const response = await ai.models.generateContent({
    model: TTS.model,
    contents: [{ role: 'user', parts: [{ text: prompt }] }],
    config: {
      responseModalities: ['AUDIO'],
      speechConfig: { voiceConfig: { prebuiltVoiceConfig: { voiceName: TTS.voice } } },
    },
  });
  const candidate = response.candidates?.[0];
  const audio = (candidate?.content?.parts || []).filter((part) => part.inlineData?.data);
  if (audio.length === 0) {
    const reason = candidate?.finishReason || response.promptFeedback?.blockReason || 'no audio parts in the response';
    throw new Error(`Gemini returned no audio (${reason})`);
  }
  return {
    mimeType: audio[0].inlineData.mimeType || 'audio/L16;rate=24000',
    data: Buffer.concat(audio.map((part) => Buffer.from(part.inlineData.data, 'base64'))),
  };
}

// Write the model's audio to `wavPath`, whatever container it arrived in.
async function saveAsWav({ mimeType, data }, wavPath) {
  if (/audio\/(l16|pcm)/i.test(mimeType)) {
    const rate = parseInt(/rate=(\d+)/i.exec(mimeType)?.[1] || '24000', 10);
    const channels = parseInt(/channels=(\d+)/i.exec(mimeType)?.[1] || '1', 10);
    await fs.writeFile(wavPath, pcmToWav(data, rate, channels));
    return;
  }
  // Already a container (wav, mp3, ogg...): let ffmpeg normalise it.
  const ext = mimeType.split('/')[1]?.split(';')[0]?.replace('mpeg', 'mp3') || 'bin';
  const source = wavPath.replace(/\.wav$/, `.source.${ext}`);
  await fs.writeFile(source, data);
  await run(FFMPEG, ['-y', '-v', 'error', '-i', source, '-c:a', 'pcm_s16le', wavPath]);
}

// Generate (or reuse) the narration for every scene. Returns the WAV paths.
// An API key is only needed when at least one clip is not already cached.
export async function synthesizeNarration(scenes, { dir, force = false, log = console.log }) {
  let ai = null;
  const client = () => {
    if (ai) return ai;
    const apiKey = process.env.GEMINI_API_KEY;
    if (!apiKey) {
      throw new Error(
        'GEMINI_API_KEY is not set and some scenes have no cached voiceover. Put the key in video/.env ' +
          '(see .env.example) or export it, or run "npm run preview" for a silent timing preview.',
      );
    }
    ai = new GoogleGenAI({ apiKey, apiVersion: TTS.apiVersion });
    return ai;
  };
  await fs.mkdir(dir, { recursive: true });

  const paths = [];
  for (const scene of scenes) {
    const name = scene.id;
    const wavPath = path.join(dir, `${name}.wav`);
    const metaPath = path.join(dir, `${name}.json`);
    const prompt = buildTtsPrompt(scene.transcript);
    const key = crypto.createHash('sha256').update(`${TTS.model}|${TTS.voice}|${prompt}`).digest('hex');

    let cached = false;
    if (!force) {
      try {
        const meta = JSON.parse(await fs.readFile(metaPath, 'utf8'));
        await fs.access(wavPath);
        cached = meta.key === key;
      } catch {
        cached = false;
      }
    }
    if (cached) {
      log(`  ${name}: reusing cached voiceover`);
      paths.push(wavPath);
      continue;
    }

    const attempts = 6;
    for (let attempt = 1; ; attempt++) {
      try {
        log(`  ${name}: requesting ${TTS.model} (voice ${TTS.voice})${attempt > 1 ? `, attempt ${attempt}` : ''}`);
        const speech = await requestSpeech(client(), prompt);
        await saveAsWav(speech, wavPath);
        await fs.writeFile(metaPath, JSON.stringify({ key, model: TTS.model, voice: TTS.voice, mimeType: speech.mimeType }, null, 2));
        break;
      } catch (err) {
        if (!ai) throw err; // no key: nothing to retry
        const { summary, waitSeconds } = describeFailure(err, attempt);
        if (attempt >= attempts) throw new Error(`Voiceover for ${name} failed after ${attempts} attempts: ${summary}`);
        log(`  ${name}: ${summary} — retrying in ${Math.ceil(waitSeconds)}s`);
        await sleep(waitSeconds * 1000);
      }
    }
    paths.push(wavPath);
  }
  return paths;
}
