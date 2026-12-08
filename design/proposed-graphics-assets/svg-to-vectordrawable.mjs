// Converts the Terminal Lens UI SVG set (art/icons/ui/*.svg) to Android VectorDrawables.
// Subset supported: <path>, <circle>, <rect> with fill/stroke (-width/-linecap/-linejoin),
// fill-rule="evenodd". currentColor bakes to #FFFFFF so Compose Icon(tint=...) colors it.
// Resource names: hyphen -> underscore, prefixed ic_. Usage: node svg-to-vectordrawable.mjs
import { mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, basename, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const SRC = join(HERE, 'ui');
const OUT = join(HERE, '..', '..', 'app', 'src', 'main', 'res', 'drawable');

const n = (v) => String(parseFloat(v));
const circleToPath = (c) =>
  `M${n(c.cx - c.r)},${n(c.cy)} a${n(c.r)},${n(c.r)} 0 1,0 ${n(2 * c.r)},0 a${n(c.r)},${n(c.r)} 0 1,0 -${n(2 * c.r)},0 Z`;
const rectToPath = (c) => {
  const x = +c.x, y = +c.y, w = +c.width, h = +c.height, rx = +(c.rx || 0);
  if (!rx) return `M${n(x)},${n(y)} h${n(w)} v${n(h)} h${n(-w)} Z`;
  return `M${n(x + rx)},${n(y)} h${n(w - 2 * rx)} a${n(rx)},${n(rx)} 0 0 1 ${n(rx)},${n(rx)} v${n(h - 2 * rx)} a${n(rx)},${n(rx)} 0 0 1 -${n(rx)},${n(rx)} h${n(-(w - 2 * rx))} a${n(rx)},${n(rx)} 0 0 1 -${n(rx)},-${n(rx)} v${n(-(h - 2 * rx))} a${n(rx)},${n(rx)} 0 0 1 ${n(rx)},-${n(rx)} Z`;
};

const attr = (tag, name) => tag.match(new RegExp(`${name}="([^"]*)"`))?.[1];

function convert(svg) {
  const view = svg.match(/viewBox="0 0 (\d+) \d+"/)[1];
  const body = svg.match(/<svg[^>]*>([\s\S]*)<\/svg>/)[1];
  const tokens = body.match(/<!--[\s\S]*?-->|<(?:path|circle|rect)\b[^>]*\/>/g) || [];
  const paths = tokens.map((tok) => {
    if (tok.startsWith('<!--')) return `    ${tok.trim()}\n`;
    let d;
    if (tok.startsWith('<circle')) {
      d = circleToPath({ cx: +attr(tok, 'cx'), cy: +attr(tok, 'cy'), r: +attr(tok, 'r') });
    } else if (tok.startsWith('<rect')) {
      d = rectToPath({ x: +attr(tok, 'x'), y: +attr(tok, 'y'), width: +attr(tok, 'width'), height: +attr(tok, 'height'), rx: attr(tok, 'rx') });
    } else {
      d = attr(tok, 'd').replace(/\s+/g, ' ').trim();
    }
    const a = [`android:pathData="${d}"`];
    const fill = attr(tok, 'fill');
    if (fill && fill !== 'none') a.push('android:fillColor="#FFFFFF"');
    if (attr(tok, 'fill-rule') === 'evenodd') a.push('android:fillType="evenOdd"');
    if (attr(tok, 'stroke')) {
      a.push('android:strokeColor="#FFFFFF"', `android:strokeWidth="${n(attr(tok, 'stroke-width'))}"`);
      if (attr(tok, 'stroke-linecap')) a.push(`android:strokeLineCap="${attr(tok, 'stroke-linecap')}"`);
      if (attr(tok, 'stroke-linejoin')) a.push(`android:strokeLineJoin="${attr(tok, 'stroke-linejoin')}"`);
    }
    return `    <path\n        ${a.join('\n        ')} />\n`;
  }).join('');
  return `<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="${view}dp"\n    android:height="${view}dp"\n    android:viewportWidth="${view}"\n    android:viewportHeight="${view}">\n${paths}</vector>\n`;
}

mkdirSync(OUT, { recursive: true });
const files = readdirSync(SRC).filter((f) => f.endsWith('.svg')).sort();
for (const f of files) {
  const name = 'ic_' + basename(f, '.svg').replaceAll('-', '_') + '.xml';
  const xml = convert(readFileSync(join(SRC, f), 'utf8'));
  // aapt performs full structural validation on the next assembleDebug
  writeFileSync(join(OUT, name), xml);
  process.stdout.write(`${name}\n`);
}
console.log(`converted ${files.length} icons -> ${OUT}`);
