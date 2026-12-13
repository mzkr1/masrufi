// Renders the legacy launcher PNGs (square and round) from the SVGs gen-skin-icons.py wrote.
const { chromium } = require('playwright'); const fs = require('fs'), path = require('path');
const res = process.argv[2], svgs = JSON.parse(fs.readFileSync('/tmp/masrufi-skin-svgs.json', 'utf8'));
const sizes = { mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 };
(async () => { const b = await chromium.launch(); const p = await b.newPage();
  for (const [name, svg] of Object.entries(svgs)) for (const [d, z] of Object.entries(sizes)) for (const round of [false, true]) {
    await p.setViewportSize({ width: z, height: z });
    // the round icon: clip the same artwork to a circle
    await p.setContent(`<html><body style="margin:0;background:transparent"><div style="width:${z}px;height:${z}px;${round ? 'border-radius:50%;overflow:hidden' : ''}">${round ? svg.replace(/<path d="M228,0h568[^>]*\/>/, m => m.replace(/d="[^"]*"/, 'd="M0,0h1024v1024h-1024z"')) : svg}</div></body></html>`);
    await p.screenshot({ path: path.join(res, `mipmap-${d}`, `ic_launcher_${name}${round ? '_round' : ''}.png`), omitBackground: true });
  }
  await b.close(); })();
