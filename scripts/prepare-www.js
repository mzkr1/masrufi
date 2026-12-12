// Builds www/ for the APK: the app page plus local copies of its libraries and fonts, so it works with no internet.
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..'), www = path.join(root, 'www'), nm = path.join(root, 'node_modules');
fs.rmSync(www, { recursive: true, force: true });
fs.mkdirSync(path.join(www, 'lib'), { recursive: true });
fs.mkdirSync(path.join(www, 'fonts'), { recursive: true });
fs.copyFileSync(path.join(nm, 'chart.js/dist/chart.umd.js'), path.join(www, 'lib/chart.umd.js'));
fs.copyFileSync(path.join(nm, 'xlsx/dist/xlsx.full.min.js'), path.join(www, 'lib/xlsx.full.min.js'));
const faces = [];
const AR = 'U+0600-06FF,U+0750-077F,U+0870-088E,U+0890-0891,U+0897-08E1,U+08E3-08FF,U+200C-200E,U+2010-2011,U+204F,U+2E41,U+FB50-FDFF,U+FE70-FE74,U+FE76-FEFC,U+102E0-102FB,U+10E60-10E7E,U+10EC2-10EC4,U+10EFC-10EFF,U+1EE00-1EEFF';
const LAT = 'U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD';
const add = (pkg, fam, sub, w, range) => {
  const f = `${pkg}-${sub}-${w}-normal.woff2`;
  fs.copyFileSync(path.join(nm, '@fontsource', pkg, 'files', f), path.join(www, 'fonts', f));
  faces.push(`@font-face{font-family:'${fam}';font-style:normal;font-weight:${w};font-display:swap;src:url(fonts/${f}) format('woff2');unicode-range:${range}}`);
};
for (const w of [400, 500, 600, 700]) { add('ibm-plex-sans-arabic', 'IBM Plex Sans Arabic', 'arabic', w, AR); add('ibm-plex-sans-arabic', 'IBM Plex Sans Arabic', 'latin', w, LAT); }
for (const w of [500, 600, 700]) add('inter-tight', 'Inter Tight', 'latin', w, LAT);
fs.writeFileSync(path.join(www, 'fonts.css'), faces.join('\n') + '\n');
let html = fs.readFileSync(path.join(root, 'web/index.html'), 'utf8');
const before = html;
html = html.replace(/<link rel="preconnect"[^>]*>\s*/g, '')
           .replace(/<link href="https:\/\/fonts\.googleapis\.com[^>]*>/, '<link href="fonts.css" rel="stylesheet">')
           // Capacitor reports the status/navigation bar sizes as --safe-area-inset-* variables
           .replace(/env\(safe-area-inset-(top|right|bottom|left)\)/g, 'var(--safe-area-inset-$1,env(safe-area-inset-$1))');
if (html === before || /fonts\.googleapis/.test(html)) throw new Error('font link not found in web/index.html');
// Where the installed app looks for updates (update.config.json -> base).
const cfgFile = path.join(root, 'update.config.json');
const cfg = fs.existsSync(cfgFile) ? JSON.parse(fs.readFileSync(cfgFile, 'utf8')) : {};
if (cfg.base) {
  if (!/^https:\/\/[^'"\s]+\/$/.test(cfg.base)) throw new Error('update.config.json: base must be an https URL ending with /');
  if (!html.includes("'__UPDATE_BASE__'")) throw new Error('update placeholder not found in web/index.html');
  html = html.replace("'__UPDATE_BASE__'", JSON.stringify(cfg.base).replace(/"/g, "'"));
}
fs.writeFileSync(path.join(www, 'index.html'), html);
console.log('www ready');
