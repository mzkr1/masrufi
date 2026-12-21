// Masrufi offline cache, page v38. The page is fetched fresh when online and served from the cache when not.
const V='masrufi-v38',FILES=["./","fonts/inter-tight-latin-500-normal.woff2","fonts/inter-tight-latin-600-normal.woff2","fonts/inter-tight-latin-700-normal.woff2","fonts/readex-pro-arabic-400-normal.woff2","fonts/readex-pro-arabic-500-normal.woff2","fonts/readex-pro-arabic-600-normal.woff2","fonts/readex-pro-arabic-700-normal.woff2","fonts/readex-pro-latin-400-normal.woff2","fonts/readex-pro-latin-500-normal.woff2","fonts/readex-pro-latin-600-normal.woff2","fonts/readex-pro-latin-700-normal.woff2","fonts.css","lib/chart.umd.js","lib/xlsx.full.min.js","index.html","icons/apple-touch-icon.png","icons/icon-192.png","icons/icon-512.png","icons/maskable-512.png","manifest.webmanifest"];
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==V).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{const r=e.request;if(r.method!=='GET'||new URL(r.url).origin!==location.origin)return;
 if(r.mode==='navigate'){const net=fetch(r).then(res=>{if(res.ok){const cp=res.clone();caches.open(V).then(c=>c.put('./',cp))}return res});
  e.respondWith(Promise.race([net,new Promise((_,no)=>setTimeout(no,4000))]).catch(()=>caches.match('./').then(m=>m||net)));return}
 e.respondWith(caches.match(r,{ignoreSearch:true}).then(m=>m||fetch(r)))});
