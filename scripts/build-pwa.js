// Builds docs/: the iPhone version, a home-screen web app served by GitHub Pages (main branch, /docs folder).
// It reuses www/ (page + local fonts and libraries) and adds a manifest, icons and an offline service worker.
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..'), www = path.join(root, 'www'), out = path.join(root, 'docs');
const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : [path.join(d, e.name)]);
fs.rmSync(out, { recursive: true, force: true });
const files = [];
const put = (rel, buf) => { fs.mkdirSync(path.dirname(path.join(out, rel)), { recursive: true }); fs.writeFileSync(path.join(out, rel), buf); files.push(rel) };
let html = fs.readFileSync(path.join(www, 'index.html'), 'utf8');
const v = +(/const APP_V=(\d+);/.exec(html) || [])[1];
if (!v) throw new Error('APP_V not found');
const head = '<link rel="manifest" href="manifest.webmanifest">\n<link rel="apple-touch-icon" href="icons/apple-touch-icon.png">\n<link rel="icon" type="image/png" sizes="192x192" href="icons/icon-192.png">\n<meta name="apple-mobile-web-app-capable" content="yes">\n<meta name="mobile-web-app-capable" content="yes">\n<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">\n<meta name="apple-mobile-web-app-title" content="Masrufi">\n';
if (!/<meta name="theme-color"[^>]*>\n/.test(html)) throw new Error('theme-color meta not found');
html = html.replace(/(<meta name="theme-color"[^>]*>\n)/, '$1' + head);
html = html.replace('</body>', `<script>if('serviceWorker' in navigator&&isSecureContext)addEventListener('load',()=>navigator.serviceWorker.register('sw.js').catch(()=>{}))</script>\n</body>`);
for (const f of walk(www)) {
  const rel = path.relative(www, f).split(path.sep).join('/');
  if (/^(cordova|cordova_plugins)\.js$|^capacitor\.config\.json$/.test(rel) || rel === 'index.html') continue;
  put(rel, fs.readFileSync(f));
}
put('index.html', html);
for (const f of fs.readdirSync(path.join(root, 'pwa/icons'))) put('icons/' + f, fs.readFileSync(path.join(root, 'pwa/icons', f)));
put('manifest.webmanifest', JSON.stringify({
  name: 'Masrufi', short_name: 'Masrufi', lang: 'ar', dir: 'rtl', start_url: './', scope: './', display: 'standalone',
  background_color: '#0b3d2e', theme_color: '#0b3d2e',
  icons: [{ src: 'icons/icon-192.png', sizes: '192x192', type: 'image/png' }, { src: 'icons/icon-512.png', sizes: '512x512', type: 'image/png' },
    { src: 'icons/maskable-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' }]
}, null, 1) + '\n');
const cached = ['./'].concat(files);
fs.writeFileSync(path.join(out, 'sw.js'), `// Masrufi offline cache, page v${v}. The page is fetched fresh when online and served from the cache when not.
const V='masrufi-v${v}',FILES=${JSON.stringify(cached)};
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==V).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{const r=e.request;if(r.method!=='GET'||new URL(r.url).origin!==location.origin)return;
 if(r.mode==='navigate'){const net=fetch(r).then(res=>{if(res.ok){const cp=res.clone();caches.open(V).then(c=>c.put('./',cp))}return res});
  e.respondWith(Promise.race([net,new Promise((_,no)=>setTimeout(no,4000))]).catch(()=>caches.match('./').then(m=>m||net)));return}
 e.respondWith(caches.match(r,{ignoreSearch:true}).then(m=>m||fetch(r)))});
`);
fs.writeFileSync(path.join(out, '.nojekyll'), '');
console.log(`docs/ ready: iPhone web app, page v${v}, ${files.length} files`);
