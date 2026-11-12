// Registers the bundled typefaces (shipped as TTFs inside npm packages, so a
// plain `npm install` is all the font setup there is).

import { createRequire } from 'node:module';
import path from 'node:path';
import { GlobalFonts } from '@napi-rs/canvas';
import { FONT } from './config.js';

const require = createRequire(import.meta.url);

const FACES = [
  ['@expo-google-fonts/unbounded', '500Medium/Unbounded_500Medium.ttf', FONT.display],
  ['@expo-google-fonts/unbounded', '700Bold/Unbounded_700Bold.ttf', FONT.display],
  ['@expo-google-fonts/unbounded', '900Black/Unbounded_900Black.ttf', FONT.display],
  ['@expo-google-fonts/space-grotesk', '500Medium/SpaceGrotesk_500Medium.ttf', FONT.sans],
  ['@expo-google-fonts/space-grotesk', '700Bold/SpaceGrotesk_700Bold.ttf', FONT.sans],
  ['@expo-google-fonts/jetbrains-mono', '500Medium/JetBrainsMono_500Medium.ttf', FONT.mono],
  ['@expo-google-fonts/jetbrains-mono', '700Bold/JetBrainsMono_700Bold.ttf', FONT.mono],
  ['@expo-google-fonts/jetbrains-mono', '800ExtraBold/JetBrainsMono_800ExtraBold.ttf', FONT.mono],
];

export function registerFonts() {
  for (const [pkg, file, alias] of FACES) {
    const root = path.dirname(require.resolve(`${pkg}/package.json`));
    const key = GlobalFonts.registerFromPath(path.join(root, file), alias);
    if (!key) throw new Error(`Could not register font ${pkg}/${file}. Run "npm install" in video/.`);
  }
}
