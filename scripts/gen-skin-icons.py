#!/usr/bin/env python3
"""Generates the Android launcher icon, legacy PNGs and widget drawables for extra colour themes,
by recolouring the purple theme's resources. Usage: python3 scripts/gen-skin-icons.py (run from the project root)."""
import os, re, subprocess, json
RES = 'android/app/src/main/res'
SRC = {'A78BFA': 0, '6D3FD1': 1, '4C2A9E': 2, '1C1240': 3, 'C4B5FD': 4, '8B5CF6': 5}  # purple palette -> lg0..lg5
SKINS = {
 'rose':     ['FF8FC0', 'D63A7C', '7A1747', '3D0A24', 'FFB3D4', 'F0609A'],
 'graphite': ['CBD5E1', '4A5462', '2A3038', '15181D', 'E2E8F0', '64748B'],
 'coffee':   ['E8C39E', '8A5A35', '4A2C18', '24150C', 'F2D8BD', 'B07A4A'],
}
def recolor(txt, pal):
    return re.sub(r'#(FF)?(' + '|'.join(SRC) + r')\b', lambda m: '#' + (m.group(1) or '') + pal[SRC[m.group(2)]], txt, flags=re.I)
def rd(p): return open(os.path.join(RES, p), encoding='utf-8').read()
def wr(p, t): open(os.path.join(RES, p), 'w', encoding='utf-8').write(t)
svgs = {}
for name, pal in SKINS.items():
    for base in ['drawable/ic_launcher_bg', 'drawable/ic_launcher_foreground', 'drawable/ic_logo']:
        wr(f'{base}_{name}.xml', recolor(rd(f'{base}_purple.xml'), pal))
    for r in ['', '_round']:
        wr(f'mipmap-anydpi-v26/ic_launcher_{name}{r}.xml', rd(f'mipmap-anydpi-v26/ic_launcher_purple{r}.xml').replace('_purple', '_' + name))
    wr(f'drawable/widget_bg_{name}.xml', recolor(rd('drawable/widget_bg_purple.xml'), pal))
    wr(f'drawable/widget_btn_{name}.xml', recolor(rd('drawable/widget_btn_purple.xml'), pal))
    # SVG copy of ic_logo for the legacy PNG icons (Android 7)
    x = recolor(rd('drawable/ic_logo_purple.xml'), pal)
    defs, n = [], [0]
    def grad(m):
        a = dict(re.findall(r'android:(\w+)="([^"]*)"', m.group(1)))
        stops = ''.join(f'<stop offset="{o}" stop-color="#{c[-6:]}"/>' for o, c in re.findall(r'android:offset="([^"]*)" android:color="([^"]*)"', m.group(2)))
        n[0] += 1; defs.append(f'<linearGradient id="g{n[0]}" gradientUnits="userSpaceOnUse" x1="{a["startX"]}" y1="{a["startY"]}" x2="{a["endX"]}" y2="{a["endY"]}">{stops}</linearGradient>')
        return f' fill="url(#g{n[0]})">'
    x = re.sub(r'><aapt:attr name="android:fillColor"><gradient ([^>]*)>(.*?)</gradient></aapt:attr></path>', lambda m: grad(m)[:-1] + '/>', x)
    x = re.sub(r'<group android:rotation="([^"]*)" android:pivotX="([^"]*)" android:pivotY="([^"]*)">', r'<g transform="rotate(\1 \2 \3)">', x).replace('</group>', '</g>')
    x = x.replace('android:pathData=', 'd=').replace('android:fillColor=', 'fill=').replace('android:fillAlpha=', 'fill-opacity=').replace('android:strokeColor=', 'stroke=').replace('android:strokeWidth=', 'stroke-width=')
    body = re.sub(r'^<vector[^>]*>|</vector>$', '', x.strip())
    svgs[name] = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="100%" height="100%"><defs>{"".join(defs)}</defs>{body}</svg>'
json.dump(svgs, open('/tmp/masrufi-skin-svgs.json', 'w'))
subprocess.run(['node', os.path.join(os.path.dirname(__file__), 'render-skin-pngs.js'), RES], check=True)
print('generated', ', '.join(SKINS))
