// Material 3 colour schemes from album art or a seed colour (same approach as Android's dynamic colour).
const { nativeImage } = require('electron');
let m;
const lib = async () => (m ??= await import('@material/material-color-utilities'));

async function seedFromImage(img) {
  const { QuantizerCelebi, Score, argbFromRgb } = await lib();
  const bmp = img.resize({ width: 72, height: 72, quality: 'good' }).toBitmap();
  const px = [];
  for (let i = 0; i + 3 < bmp.length; i += 4) px.push(argbFromRgb(bmp[i + 2], bmp[i + 1], bmp[i]));
  return Score.score(QuantizerCelebi.quantize(px, 96))[0];
}

const ROLES = ['primary', 'onPrimary', 'primaryContainer', 'onPrimaryContainer', 'secondary', 'onSecondary', 'secondaryContainer', 'onSecondaryContainer',
  'tertiary', 'onTertiary', 'tertiaryContainer', 'onTertiaryContainer', 'error', 'onError', 'errorContainer', 'onErrorContainer', 'surface', 'onSurface',
  'surfaceVariant', 'onSurfaceVariant', 'outline', 'outlineVariant', 'surfaceContainerLowest', 'surfaceContainerLow', 'surfaceContainer',
  'surfaceContainerHigh', 'surfaceContainerHighest', 'inverseSurface', 'inverseOnSurface'];

async function scheme(seed, dark) {
  const { SchemeTonalSpot, SchemeMonochrome, Hct, MaterialDynamicColors, hexFromArgb } = await lib();
  const hct = Hct.fromInt(seed >>> 0);
  const s = hct.chroma < 6 ? new SchemeMonochrome(hct, dark, 0) : new SchemeTonalSpot(hct, dark, 0);
  const mdc = new MaterialDynamicColors();
  const out = {};
  for (const r of ROLES) {
    const c = typeof mdc[r] === 'function' ? mdc[r]() : MaterialDynamicColors[r];
    if (c) out[r] = hexFromArgb(c.getArgb(s));
  }
  return out;
}
module.exports = { seedFromImage, scheme, nativeImage };
