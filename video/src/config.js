// Global constants for the NEC explainer pipeline: frame geometry, palette,
// fonts, timing rules and the Gemini TTS prompt template.

export const W = 1920;
export const H = 1080;
export const FPS = 24;

export const OUTPUT_NAME = 'nec_mastery_explainer.mp4';
export const TITLE =
  'The National Electrical Code (NFPA 70): From 1897 to the Modern Grid — ' +
  'Why Knowing the Code Separates Pros from Installers';

// Liquid chrome / dark cosmic palette. The four signal colours from the brief
// (yellow, cyan, red, copper) stay as meaning-carrying accents on top of it.
export const P = {
  void: '#030208',
  ink: '#07051A',
  deep: '#0D0A26',
  indigo: '#1B1464',
  violet: '#8A5CFF',
  magenta: '#FF3DF2',
  cyan: '#00E5FF',
  yellow: '#FFD600',
  red: '#FF2A54',
  copper: '#D97736',
  green: '#3DFFB0',
  white: '#F4F6FF',
  silver: '#C9CEE0',
  steel: '#7C84A6',
  gunmetal: '#1E2236',
};

export const FONT = {
  display: 'NecDisplay',
  sans: 'NecSans',
  mono: 'NecMono',
};

export const TIMING = {
  targetSeconds: 90, // the finished film is fitted to this length
  lead: 0.2, // beat before each scene's voiceover starts
  tail: 0.55, // minimum hold after the voiceover ends
  outro: 1.5, // extra hold on the closing shot before it fades
  transition: 0.4, // liquid-chrome iris, each side of a scene cut
  maxTempo: 1.3, // most the narration may be sped up to hit the target
  finalFade: 0.7,
};

export const TTS = {
  model: 'gemini-3.1-flash-tts-preview',
  // Preview models are served from the beta endpoint; @google/genai 3.x
  // defaults to the stable v1 endpoint, so this is set explicitly.
  get apiVersion() {
    return process.env.GEMINI_API_VERSION || 'v1beta';
  },
  // Read lazily so a value from .env (loaded by build.js) is honoured.
  get voice() {
    return process.env.GEMINI_TTS_VOICE || 'Charon';
  },
};

// The Director's Note wrapper every scene transcript is sent with.
export function buildTtsPrompt(transcript) {
  return [
    '# Audio Profile',
    'A sharp, authoritative master electrician and technical narrator.',
    "# Director's Note",
    'Style: Confident, punchy, articulate, and street-smart yet deeply technical. ' +
      'Pace: Dynamic and engaging. Accent: General American.',
    '## Scene:',
    'High-production animated explainer on the history, power, and financial ' +
      'advantage of mastering the National Electrical Code (NEC).',
    '## Sample Context:',
    'Inspiring, authoritative, and eye-opening for tradespeople and engineers.',
    '## Transcript:',
    transcript,
  ].join('\n');
}
