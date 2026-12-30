"""
Genera le immagini delle schermate per il README (inglese e italiano).

L'app blocca gli screenshot per proteggere i documenti (FLAG_SECURE), quindi le
schermate sono ricostruite in HTML con gli stessi colori, il carattere Plus
Jakarta Sans, le icone Material e i testi presi da tools/strings_part*.py.
I dati mostrati sono di fantasia.

Uso: python3 tools/screenshots/make_screenshots.py
Richiede: pip install playwright python-stdnum  (e Google Chrome installato)
"""
import base64
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools'))
import strings_part1, strings_part2, strings_part3, strings_part4  # noqa: E402,F401
from strings_part1 import S, P  # noqa: E402,F401
sys.path.insert(0, os.path.join(ROOT, 'tools', 'avatars'))
import make_avatars  # noqa: E402

FONT_DIR = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'font')
OUT = os.path.join(ROOT, 'docs', 'screenshots')
W, H = 393, 852
CHROME = os.environ.get('CHROME', '/usr/bin/google-chrome')

LIGHT = dict(
    primary='#1A73C8', onPrimary='#FFFFFF', primaryContainer='#D3E4FF', onPrimaryContainer='#001C3A',
    secondaryContainer='#D7E3F7', onSecondaryContainer='#101C2B', tertiary='#8B5000',
    tertiaryContainer='#FFDCBE', onTertiaryContainer='#2C1600', error='#BA1A1A', errorContainer='#FFDAD6',
    bg='#F8F9FF', onSurface='#191C20', onSurfaceVariant='#43474E', outline='#73777F', outlineVariant='#C3C7CF',
    low='#F1F4FA', cont='#EBEEF5', high='#E5E8EF', highest='#DFE2E9', lowest='#FFFFFF',
    heroA='#1A73C8', heroB='#35A0E8',
)
DARK = dict(
    primary='#9ECAFF', onPrimary='#003258', primaryContainer='#00497D', onPrimaryContainer='#D1E4FF',
    secondaryContainer='#3B4858', onSecondaryContainer='#D7E3F7', tertiary='#FFB870',
    tertiaryContainer='#693C00', onTertiaryContainer='#FFDCBE', error='#FFB4AB', errorContainer='#93000A',
    bg='#111418', onSurface='#E1E2E8', onSurfaceVariant='#C3C7CF', outline='#8D9199', outlineVariant='#43474E',
    low='#191C20', cont='#1D2024', high='#272A2F', highest='#32353A', lowest='#0C0E12',
    heroA='#0B3D6E', heroB='#1A5C9A',
)
AVATARS = ['#2E7D6F', '#5C6BC0', '#D9764A', '#8E5BA8', '#3D8FC7', '#C2547A']


def t(key, lang, *args):
    text = S[key][0 if lang == 'en' else 1]
    for i, a in enumerate(args, 1):
        text = text.replace('%%%d$s' % i, str(a)).replace('%%%d$d' % i, str(a))
    return text


def pl(key, n, lang):
    one, other = P[key]
    text = (one if n == 1 else other)[0 if lang == 'en' else 1]
    return text.replace('%d', str(n))


def icon(name, size=24, color='currentColor', extra=''):
    with open(os.path.join(HERE, 'icons', name + '.svg')) as f:
        svg = f.read()
    svg = svg.replace('width="24" height="24"', f'width="{size}" height="{size}" fill="{color}" style="flex:none;{extra}"')
    return svg


def cards_illustration(w, h, card='#FFFFFF', accent='#1A73C8', badge='#FFB870', warning=False):
    """Stesso disegno di CardsIllustration in Components.kt."""
    card_w = w * 0.72
    card_h = card_w / 1.586
    cx, cy = w * 0.5, h * 0.52
    r = card_h * 0.12
    parts = []

    def one(angle, dx, dy, alpha, details):
        px, py = cx + dx, cy + dy
        x, y = px - card_w / 2, py - card_h / 2
        g = [f'<g transform="rotate({angle} {px:.2f} {py:.2f})">',
             f'<rect x="{x:.2f}" y="{y:.2f}" width="{card_w:.2f}" height="{card_h:.2f}" rx="{r:.2f}" fill="{card}" fill-opacity="{alpha}"/>']
        if details:
            photo = card_h * 0.42
            g.append(f'<rect x="{x + card_w * 0.09:.2f}" y="{y + card_h * 0.22:.2f}" width="{photo * 0.82:.2f}" height="{photo:.2f}" rx="{photo * 0.18:.2f}" fill="{accent}" fill-opacity="0.85"/>')
            lx = x + card_w * 0.42
            for i, (yy, ln) in enumerate([(0.28, 0.44), (0.46, 0.34), (0.62, 0.24)]):
                g.append(f'<rect x="{lx:.2f}" y="{y + card_h * yy:.2f}" width="{card_w * ln:.2f}" height="{card_h * 0.07:.2f}" rx="{card_h * 0.035:.2f}" fill="{accent}" fill-opacity="{0.8 if i == 0 else 0.35}"/>')
            g.append(f'<rect x="{x + card_w * 0.09:.2f}" y="{y + card_h * 0.8:.2f}" width="{card_w * 0.82:.2f}" height="{card_h * 0.06:.2f}" rx="{card_h * 0.03:.2f}" fill="{accent}" fill-opacity="0.18"/>')
        g.append('</g>')
        parts.append(''.join(g))

    one(-14, -w * 0.06, -h * 0.08, 0.28, False)
    one(-5, -w * 0.02, -h * 0.03, 0.5, False)
    one(6, w * 0.03, h * 0.04, 1, True)
    br = card_h * 0.2
    bx, by = cx + card_w * 0.42, cy - card_h * 0.36
    sw = br * 0.22
    if warning:
        parts.append(f'<circle cx="{bx:.2f}" cy="{by:.2f}" r="{br:.2f}" fill="{badge}"/>')
        parts.append(f'<line x1="{bx:.2f}" y1="{by - br * 0.45:.2f}" x2="{bx:.2f}" y2="{by + br * 0.1:.2f}" stroke="{card}" stroke-width="{sw:.2f}" stroke-linecap="round"/>')
        parts.append(f'<circle cx="{bx:.2f}" cy="{by + br * 0.45:.2f}" r="{sw * 0.6:.2f}" fill="{card}"/>')
    else:
        parts.append(f'<circle cx="{bx:.2f}" cy="{by:.2f}" r="{br:.2f}" fill="{card}"/>')
        parts.append(f'<polyline points="{bx - br * 0.42:.2f},{by:.2f} {bx - br * 0.1:.2f},{by + br * 0.32:.2f} {bx + br * 0.45:.2f},{by - br * 0.3:.2f}" fill="none" stroke="{accent}" stroke-width="{sw:.2f}" stroke-linecap="round" stroke-linejoin="round"/>')
    return f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}">{"".join(parts)}</svg>'


def app_icon(size):
    """L'icona dell'app (ic_launcher_foreground su sfondo verde petrolio)."""
    return f'''<svg width="{size}" height="{size}" viewBox="18 18 72 72"><rect x="18" y="18" width="72" height="72" rx="20" fill="#1C7ED7"/>
<path fill="#FFFFFF" d="M31,37h46a7,7 0 0 1 7,7v22a7,7 0 0 1 -7,7h-46a7,7 0 0 1 -7,-7v-22a7,7 0 0 1 7,-7z"/>
<path fill="#1C7ED7" d="M41,52m-5.5,0a5.5,5.5 0 1,0 11,0a5.5,5.5 0 1,0 -11,0"/><path fill="#1C7ED7" d="M32,67a9,8 0 0 1 18,0z"/>
<path fill="#1C7ED7" d="M56,47h20a2,2 0 0 1 0,4h-20a2,2 0 0 1 0,-4z"/><path fill="#9CC8F0" d="M56,55h15a1.5,1.5 0 0 1 0,3h-15a1.5,1.5 0 0 1 0,-3z"/>
<path fill="#9CC8F0" d="M56,62h10a1.5,1.5 0 0 1 0,3h-10a1.5,1.5 0 0 1 0,-3z"/></svg>'''


_FONT_CACHE = {}


def _font64(name):
    """I font sono incorporati nella pagina: le pagine generate non possono leggere file locali."""
    if name not in _FONT_CACHE:
        with open(os.path.join(FONT_DIR, f'jakarta_{name}.ttf'), 'rb') as f:
            _FONT_CACHE[name] = base64.b64encode(f.read()).decode()
    return _FONT_CACHE[name]


def _img64(path):
    with open(path, 'rb') as f:
        return 'data:image/png;base64,' + base64.b64encode(f.read()).decode()


def css(c):
    fonts = ''.join(
        f"@font-face{{font-family:Jakarta;src:url(data:font/ttf;base64,{_font64(n)}) format('truetype');font-weight:{wgt}}}"
        for n, wgt in [('regular', 400), ('medium', 500), ('semibold', 600), ('bold', 700), ('extrabold', 800)])
    return fonts + f'''
*{{box-sizing:border-box}}
body{{margin:0;font-family:Jakarta,sans-serif;-webkit-font-smoothing:antialiased}}
.screen{{width:{W}px;height:{H}px;background:{c['bg']};color:{c['onSurface']};position:relative;overflow:hidden}}
.status{{height:40px;display:flex;justify-content:space-between;align-items:center;padding:0 26px;font-size:14px;font-weight:600}}
.status .r{{display:flex;gap:6px;align-items:center}}
.bar{{height:64px;display:flex;align-items:center;padding:0 4px}}
.ib{{width:48px;height:48px;display:flex;align-items:center;justify-content:center;color:{c['onSurfaceVariant']}}}
.bar .title{{font-size:22px;font-weight:600;flex:1;padding-left:4px;line-height:28px}}
.bar .sub{{font-size:14px;color:{c['onSurfaceVariant']};font-weight:400;line-height:20px}}
.large{{font-size:28px;font-weight:700;padding:4px 16px 18px;line-height:36px}}
.content{{padding:0 16px}}
.section{{font-size:14px;font-weight:600;color:{c['primary']};padding:12px 4px 4px;line-height:20px}}
.card{{background:{c['low']};border-radius:20px}}
.row{{display:flex;align-items:center}}
.gap10>*+*{{margin-top:10px}}
.titleM{{font-size:16px;font-weight:600;line-height:24px}}
.bodyM{{font-size:14px;line-height:20px}}
.bodyS{{font-size:12px;line-height:16px}}
.labelM{{font-size:12px;font-weight:500;line-height:16px}}
.labelL{{font-size:14px;font-weight:600;line-height:20px}}
.muted{{color:{c['onSurfaceVariant']}}}
.mono{{font-family:'DejaVu Sans Mono',monospace;letter-spacing:.2px}}
.avatar{{width:44px;height:44px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-weight:700;font-size:16px;flex:none}}
.docbox{{width:44px;height:44px;border-radius:14px;background:{c['primaryContainer']};color:{c['onPrimaryContainer']};display:flex;align-items:center;justify-content:center;flex:none}}
.pill{{display:inline-block;border-radius:999px;padding:4px 10px;font-size:12px;font-weight:500;line-height:16px}}
.fab{{position:absolute;right:16px;bottom:30px;height:56px;border-radius:16px;background:{c['primaryContainer']};color:{c['onPrimaryContainer']};display:flex;align-items:center;gap:10px;padding:0 20px 0 16px;font-size:14px;font-weight:600;box-shadow:0 3px 8px rgba(0,0,0,.18)}}
.navbar{{position:absolute;bottom:8px;left:50%;transform:translateX(-50%);width:108px;height:4px;border-radius:2px;background:{c['onSurface']};opacity:.85}}
.inforow{{display:flex;align-items:center;padding:12px 16px}}
.inforow .l{{font-size:12px;font-weight:500;color:{c['onSurfaceVariant']};line-height:16px}}
.inforow .v{{font-size:16px;line-height:24px}}
.inforow .copy{{color:{c['primary']};margin-left:auto}}
.btn-outline{{border:1px solid {c['outline']};border-radius:999px;height:40px;display:flex;align-items:center;justify-content:center;gap:8px;font-size:14px;font-weight:600;color:{c['primary']}}}
'''


def status_bar(c):
    batt = f'<svg width="25" height="12" viewBox="0 0 25 12"><rect x=".5" y=".5" width="21" height="11" rx="3" fill="none" stroke="{c["onSurface"]}"/><rect x="2" y="2" width="15" height="8" rx="1.5" fill="{c["onSurface"]}"/><rect x="22.5" y="4" width="2" height="4" rx="1" fill="{c["onSurface"]}"/></svg>'
    sig = f'<svg width="17" height="12" viewBox="0 0 17 12">' + ''.join(
        f'<rect x="{i * 4.3:.1f}" y="{9 - i * 3}" width="3" height="{3 + i * 3}" rx="1" fill="{c["onSurface"]}"/>' for i in range(4)) + '</svg>'
    wifi = f'<svg width="16" height="12" viewBox="0 0 16 12"><path d="M8 11.5l2.6-3.2a4 4 0 0 0-5.2 0zM2.2 5.1a9 9 0 0 1 11.6 0l-1.6 2a6.5 6.5 0 0 0-8.4 0zM0 2.4a12.6 12.6 0 0 1 16 0l-1.4 1.8a10.4 10.4 0 0 0-13.2 0z" fill="{c["onSurface"]}"/></svg>'
    return f'<div class="status"><span>9:41</span><span class="r">{sig}{wifi}{batt}</span></div>'


def id_card(side, lang, rotate=0, scale=1.0):
    """Tessera di fantasia, chiaramente marcata come esempio."""
    title = 'IDENTITY CARD' if lang == 'en' else "CARTA D'IDENTITÀ"
    common = f'width:100%;height:100%;border-radius:10px;position:relative;overflow:hidden;font-family:Jakarta;transform:rotate({rotate}deg) scale({scale})'
    if side == 'front':
        return f'''<div style="{common};background:linear-gradient(135deg,#E6F0F7,#EFE6F1 60%,#E8F3EC)">
<div style="position:absolute;left:0;right:0;top:0;height:18%;background:linear-gradient(90deg,#3D6E9E,#5C8DBF);color:#fff;font-size:8px;font-weight:700;letter-spacing:1px;display:flex;align-items:center;padding-left:8px">{title}</div>
<div style="position:absolute;left:7%;top:27%;width:26%;height:58%;border-radius:5px;background:linear-gradient(180deg,#C9D3DC,#AEBBC6);display:flex;align-items:flex-end;justify-content:center;overflow:hidden">
<div style="width:62%;height:44%;border-radius:50% 50% 0 0;background:#8193A3"></div></div>
<div style="position:absolute;left:7%;top:27%;width:26%;height:58%"><div style="width:32%;height:28%;border-radius:50%;background:#8193A3;margin:14% auto 0"></div></div>
<div style="position:absolute;left:39%;top:27%;font-size:6.5px;line-height:1.55;color:#36414C">
<div style="opacity:.6">COGNOME / SURNAME</div><div style="font-weight:700;font-size:8.5px">BIANCHI</div>
<div style="opacity:.6">NOME / NAME</div><div style="font-weight:700;font-size:8.5px">GIULIA</div>
<div style="opacity:.6">NATA IL / BORN</div><div style="font-weight:700;font-size:8px">12.03.1988</div></div>
<div style="position:absolute;right:6%;bottom:8%;font-size:8px;font-weight:700;color:#C2547A;letter-spacing:.5px">CA12345AB</div>
<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;transform:rotate(-18deg);color:rgba(194,84,122,.25);font-weight:800;font-size:22px;letter-spacing:3px">SPECIMEN</div></div>'''
    mrz = 'C&lt;ITACA12345AB&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;<br>8803124F3103127ITA&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;0<br>BIANCHI&lt;&lt;GIULIA&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;&lt;'
    bars = ''.join(f'<div style="width:{w}px;background:#36414C;margin-right:{m}px"></div>' for w, m in
                   [(2, 1), (1, 2), (3, 1), (1, 1), (2, 2), (1, 1), (3, 2), (1, 1), (2, 1), (1, 2), (2, 1), (3, 1), (1, 2), (2, 1), (1, 1), (3, 2), (1, 1), (2, 1), (1, 2), (2, 2), (1, 1), (3, 1), (2, 1), (1, 2), (2, 1), (1, 1)])
    return f'''<div style="{common};background:linear-gradient(135deg,#EEF2F5,#E9EEF4)">
<div style="position:absolute;left:8%;top:12%;height:26%;display:flex">{bars}</div>
<div style="position:absolute;left:6%;right:6%;bottom:9%;font-family:'DejaVu Sans Mono',monospace;font-size:7px;line-height:1.35;color:#36414C;letter-spacing:.6px">{mrz}</div>
<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;transform:rotate(-18deg);color:rgba(194,84,122,.25);font-weight:800;font-size:22px;letter-spacing:3px">SPECIMEN</div></div>'''


def expiry_pill(c, text, kind='ok'):
    bg, fg = {'ok': (c['highest'], c['onSurfaceVariant']), 'soon': (c['tertiaryContainer'], c['onTertiaryContainer']),
              'expired': (c['errorContainer'], c['error'])}[kind]
    return f'<span class="pill" style="background:{bg};color:{fg}">{text}</span>'


def doc_card(c, icon_name, title, number=None, pill=None, flag=''):
    num = f'<div class="bodyM muted mono">{number}</div>' if number else ''
    return f'''<div class="card row" style="padding:16px">
<div class="docbox">{icon(icon_name)}</div>
<div style="flex:1;margin-left:14px"><div class="titleM">{title} {flag}</div>{num}{('<div style="margin-top:6px">' + pill + '</div>') if pill else ''}</div>
<span class="muted">{icon('chevron_right')}</span></div>'''


def animal(name, size):
    return f'<div style="width:{size}px;height:{size}px;border-radius:50%;overflow:hidden;flex:none">{make_avatars.to_svg(name, size)}</div>'


def person_card(c, letter, color, name, sub, warning=False, vehicle=False, pic=None):
    av = icon('directions_car', 22, '#fff') if vehicle else letter
    warn = f'<span style="color:{c["error"]};margin-right:4px">{icon("warning")}</span>' if warning else ''
    avatar = animal(pic, 44) if pic else f'<div class="avatar" style="background:{color}">{av}</div>'
    return f'''<div class="card row" style="padding:16px">
{avatar}
<div style="flex:1;margin-left:14px"><div class="titleM">{name}</div><div class="bodyM muted">{sub}</div></div>
{warn}<span class="muted">{icon('chevron_right')}</span></div>'''


# Tessere di fantasia, senza marchi veri: nome, icona, colore (CardColors in CardCatalog.kt), a chi, saldo.
STORE_CARDS = [
    (('Supermarket', 'Supermercato'), 'shopping_cart', '#2E7D32', 'Giulia Bianchi', None),
    (('Gift card', 'Carta regalo'), 'loyalty', '#7B3FA0', 'Marco Bianchi', ('€35.50', '35,50 €')),
    (('Pharmacy', 'Farmacia'), 'local_pharmacy', '#00766C', 'Giulia Bianchi', None),
]


def card_tile(card, lang):
    """Come StoreCardTile in CardScreens.kt."""
    i = 0 if lang == 'en' else 1
    name, icon_name, color, holder, balance = card
    amount = f'<span class="labelL">{balance[i]}</span>' if balance else ''
    return f'''<div style="width:158px;height:{158 / 1.586:.1f}px;flex:none;border-radius:18px;background:{color};color:#fff;padding:12px;display:flex;flex-direction:column;justify-content:space-between">
<div class="row" style="justify-content:space-between">{icon(icon_name, 20, '#fff')}{amount}</div>
<div><div class="titleM">{name[i]}</div><div class="labelM">{holder}</div></div></div>'''


def ean13(first12):
    """Moduli (0 e 1) di un EAN-13 vero, con la cifra di controllo. Restituisce (numero, moduli)."""
    left = ['0001101', '0011001', '0010011', '0111101', '0100011', '0110001', '0101111', '0111011', '0110111', '0001011']
    parity = ['LLLLLL', 'LLGLGG', 'LLGGLG', 'LLGGGL', 'LGLLGG', 'LGGLLG', 'LGGGLL', 'LGLGLG', 'LGLGGL', 'LGGLGL']
    total = sum(int(d) * (3 if i % 2 else 1) for i, d in enumerate(first12))
    code = first12 + str(-total % 10)
    right = [''.join('10'[int(b)] for b in p) for p in left]
    bits = ''.join(left[int(d)] if p == 'L' else right[int(d)][::-1] for d, p in zip(code[1:7], parity[int(code[0])]))
    return code, '101' + bits + '01010' + ''.join(right[int(d)] for d in code[7:]) + '101'


# ---------- Schermate ----------

def screen_home(lang, c, dark=False):
    hero_text = pl('hero_to_renew', 1, lang)
    counts = ' · '.join([pl('hero_people', 3, lang), pl('hero_vehicles', 1, lang), pl('documents_count', 9, lang)])
    soon = pl('expires_in_days', 41, lang)
    what = t('calendar_of', lang, t('doc_passport', lang), 'Sofia Bianchi')
    next_text = t('hero_next', lang, what, soon[0].lower() + soon[1:])
    return f'''<div class="screen">{status_bar(c)}
<div class="bar" style="justify-content:flex-end"><span class="ib">{icon('flight_takeoff')}</span><span class="ib">{icon('share')}</span><span class="ib">{icon('settings')}</span></div>
<div class="large">{t('home_title', lang)}</div>
<div class="content gap10">
<div style="border-radius:28px;background:linear-gradient(135deg,{c['heroA']},{c['heroB']});color:#fff;padding:20px">
 <div class="row" style="align-items:flex-start">
  <div style="flex:1">
   <div class="row labelM" style="opacity:.8;gap:6px">{icon('lock', 14, '#fff')}<span>{t('hero_private', lang)}</span></div>
   <div style="font-size:24px;font-weight:700;line-height:32px;margin-top:10px">{hero_text}</div>
   <div class="bodyM" style="opacity:.9;margin-top:4px">{counts}</div>
  </div>
  <div style="margin-left:8px">{cards_illustration(96, 88, '#FFFFFF', c['heroA'], '#FFB870', True)}</div>
 </div>
 <div class="row bodyM" style="margin-top:14px;background:rgba(255,255,255,.16);border-radius:16px;padding:10px 14px;gap:10px">{icon('event', 18, '#fff')}<span>{next_text}</span></div>
</div>
<div class="row"><div class="section" style="flex:1">{t('cards_title', lang)}</div><span class="labelL" style="color:{c['primary']};padding:12px 12px 4px">{t('cards_see_all', lang)}</span></div>
<div style="display:flex;gap:10px;margin-right:-16px;overflow:hidden">{''.join(card_tile(card, lang) for card in STORE_CARDS)}</div>
<div class="section">{t('section_to_renew', lang)}</div>
<div class="row" style="background:{c['tertiaryContainer']};color:{c['onTertiaryContainer']};border-radius:20px;padding:16px">
 {icon('flight')}<div style="flex:1;margin-left:14px"><div class="titleM">{t('doc_passport', lang)}</div><div class="bodyM">Sofia Bianchi</div></div>
 <span class="labelL">{soon}</span></div>
<div class="section">{t('section_family', lang)}</div>
{person_card(c, 'G', AVATARS[0], 'Giulia Bianchi', pl('documents_count', 4, lang), pic='fox')}
{person_card(c, 'M', AVATARS[1], 'Marco Bianchi', pl('documents_count', 3, lang), pic='bear')}
{person_card(c, 'S', AVATARS[2], 'Sofia Bianchi', pl('documents_count', 2, lang), warning=True, pic='rabbit')}
<div class="section">{t('section_vehicles', lang)}</div>
{person_card(c, '', AVATARS[3], 'Fiat Panda', 'AB123CD · ' + pl('documents_count', 3, lang), vehicle=True, pic='car')}
</div>
<div class="fab">{icon('add')}<span>{t('add', lang)}</span></div><div class="navbar"></div></div>'''


def screen_document(lang, c):
    exp = t('expires_on', lang, '12 Mar 2031' if lang == 'en' else '12 mar 2031')
    return f'''<div class="screen">{status_bar(c)}
<div class="bar"><span class="ib">{icon('arrow_back')}</span>
 <div style="flex:1;padding-left:4px"><div class="title">{t('doc_id_card', lang)}</div><div class="sub">Giulia Bianchi</div></div>
 <span class="ib">{icon('share')}</span><span class="ib">{icon('edit')}</span><span class="ib">{icon('delete')}</span></div>
<div class="content" style="padding-top:8px">
<div class="row" style="gap:12px">
 <div style="flex:1"><div style="aspect-ratio:1.586;border-radius:14px;overflow:hidden">{id_card('front', lang)}</div><div class="labelM muted" style="margin:4px 2px 0">{t('front', lang)}</div></div>
 <div style="flex:1"><div style="aspect-ratio:1.586;border-radius:14px;overflow:hidden">{id_card('back', lang)}</div><div class="labelM muted" style="margin:4px 2px 0">{t('back_side', lang)}</div></div>
</div>
<div class="row" style="margin-top:16px"><span style="font-size:18px">🇮🇹</span>
 <div style="flex:1;margin-left:8px"><div class="bodyM">{'Italy' if lang == 'en' else 'Italia'}</div><div class="bodyS muted">Carta d'identità elettronica (CIE)</div></div>
 {expiry_pill(c, exp)}</div>
<div class="card" style="margin-top:16px;padding:4px 0">
 <div class="inforow"><div><div class="l">{t('field_number', lang)}</div><div class="v mono">CA12345AB</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">{t('field_issued_by', lang)}</div><div class="v">Comune di Bologna</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">{t('field_issue_date', lang)}</div><div class="v">{'12 Mar 2021' if lang == 'en' else '12 mar 2021'}</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">{t('field_expiry', lang)}</div><div class="v">{'12 Mar 2031' if lang == 'en' else '12 mar 2031'}</div></div><span class="copy">{icon('content_copy')}</span></div>
</div>
<div class="row bodyM muted" style="margin-top:16px;gap:8px">{icon('notifications_active', 18)}<span>{t('reminder_3m', lang)}</span></div>
<div class="row bodyM" style="margin-top:12px;gap:8px"><span style="color:{c['primary']}">{icon('event_available', 18)}</span><span style="flex:1">{t('in_calendar', lang)}</span><span class="labelL" style="color:{c['primary']};padding:0 12px">{t('remove', lang)}</span></div>
<div class="btn-outline" style="margin-top:16px">{icon('autorenew', 18)}{t('renewed_button', lang)}</div>
</div><div class="navbar"></div></div>'''


def screen_person(lang, c):
    years = pl('age_years', 38, lang)
    health_rows = [(t('blood_type', lang), 'A+'), (t('allergies', lang), 'Penicillin' if lang == 'en' else 'Penicillina')]
    return f'''<div class="screen">{status_bar(c)}
<div class="bar"><span class="ib">{icon('arrow_back')}</span><div class="title">Giulia Bianchi</div>
 <span class="ib">{icon('share')}</span><span class="ib">{icon('edit')}</span><span class="ib">{icon('delete')}</span></div>
<div class="content gap10">
<div class="row" style="padding:8px 0">{animal('fox', 64)}
 <div style="margin-left:16px"><div style="font-size:24px;font-weight:700;line-height:32px">Giulia Bianchi</div><div class="bodyM muted">{years}</div></div></div>
<div class="card" style="padding:4px 0">
 <div class="inforow"><div><div class="l">{t('fiscal_code', lang)}</div><div class="v mono">BNCGLI88C52A944I</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">🇸🇪 Personnummer</div><div class="v mono">880312-2426</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">{t('birth_place', lang)}</div><div class="v">Bologna (BO)</div></div><span class="copy">{icon('content_copy')}</span></div>
</div>
<div class="card" style="padding:4px 0">
 <div class="section" style="padding:12px 16px 0">{t('health_title', lang)}</div>
 {''.join(f'<div class="inforow"><div><div class="l">{a}</div><div class="v">{b}</div></div><span class="copy">{icon("content_copy")}</span></div>' for a, b in health_rows)}
 <div class="inforow"><div><div class="l">{t('emergency_contact', lang)}</div><div class="v">Marco ({'husband' if lang == 'en' else 'marito'})</div><div class="bodyM mono">+39 333 123 4567</div></div><span class="copy">{icon('call')}</span></div>
</div>
<div class="section">{t('section_documents', lang)}</div>
{doc_card(c, 'badge', t('doc_id_card', lang), 'CA12345AB', expiry_pill(c, t('expires_on', lang, '12 Mar 2031' if lang == 'en' else '12 mar 2031')), '🇮🇹')}
{doc_card(c, 'local_hospital', t('doc_health_card', lang), '80380001200123456789', expiry_pill(c, t('expires_on', lang, '5 Oct 2029' if lang == 'en' else '5 ott 2029')), '🇮🇹')}
</div>
<div class="fab">{icon('note_add')}<span>{t('add_document', lang)}</span></div><div class="navbar"></div></div>'''


def screen_share(lang, c):
    def check(on, mixed=False):
        if on or mixed:
            mark = icon('remove' if mixed else 'check', 16, c['onPrimary'])
            return f'<span style="width:18px;height:18px;border-radius:2px;background:{c["primary"]};display:flex;align-items:center;justify-content:center;flex:none">{mark}</span>'
        return f'<span style="width:18px;height:18px;border-radius:2px;border:2px solid {c["onSurfaceVariant"]};flex:none"></span>'

    def chip(text, on):
        if on:
            return f'<span class="labelL" style="height:32px;padding:0 12px;border-radius:8px;background:{c["secondaryContainer"]};color:{c["onSecondaryContainer"]};display:flex;align-items:center;gap:6px">{icon("check", 18, c["onSecondaryContainer"])}{text}</span>'
        return f'<span class="labelL" style="height:32px;padding:0 12px;border-radius:8px;border:1px solid {c["outline"]};display:flex;align-items:center">{text}</span>'

    def group(pic, name, sub, state, docs=None):
        selected = state in ('on', 'mixed')
        sub_color = c['primary'] if selected else c['onSurfaceVariant']
        head = (f'<div class="row" style="padding:12px 8px 12px 14px;gap:12px">{animal(pic, 40)}'
                f'<div style="flex:1"><div class="titleM">{name}</div><div class="bodyS" style="color:{sub_color}">{sub}</div></div>'
                f'{check(state == "on", state == "mixed")}<span class="muted" style="margin:0 4px 0 10px">{icon("expand_less" if docs else "expand_more")}</span></div>')
        body = ''
        if docs:
            body = f'<div style="height:1px;background:{c["outlineVariant"]};margin:0 14px"></div>' + ''.join(
                f'<div class="row" style="padding:9px 16px 9px 18px;gap:16px">{icon(ic, 22, c["primary"])}'
                f'<div style="flex:1"><div style="font-size:16px;line-height:22px">{title}</div><div class="bodyS muted">{exp}</div></div>{check(on)}</div>'
                for ic, title, exp, on in docs)
        return f'<div class="card" style="padding:0;overflow:hidden">{head}{body}</div>'

    def y(d_en, d_it):
        return t('expires_on', lang, d_en if lang == 'en' else d_it)
    giulia = [('badge', t('doc_id_card', lang), y('12 Mar 2031', '12 mar 2031'), True),
              ('local_hospital', t('doc_health_card', lang), y('5 Oct 2029', '5 ott 2029'), False),
              ('flight', t('doc_passport', lang), y('20 Jun 2032', '20 giu 2032'), True),
              ('directions_car', t('doc_driving_licence', lang), y('3 Feb 2030', '3 feb 2030'), False)]
    cats = [(t('share_cat_all', lang), True), (t('share_cat_identity', lang), False),
            (t('share_cat_health', lang), False), (t('share_cat_vehicle', lang), False)]
    return f'''<div class="screen">{status_bar(c)}
<div class="bar"><span class="ib">{icon('close')}</span><div class="title">{t('share_choose_title', lang)}</div></div>
<div class="content gap10">
<div class="row" style="gap:8px">{''.join(chip(a, b) for a, b in cats)}</div>
{group('fox', 'Giulia Bianchi', t('share_person_selected', lang, 2, 4), 'mixed', giulia)}
{group('bear', 'Marco Bianchi', t('share_person_selected', lang, 3, 3), 'on')}
{group('rabbit', 'Sofia Bianchi', pl('share_person_docs', 2, lang), 'off')}
{group('car', 'Fiat Panda', pl('share_person_docs', 3, lang), 'off')}
</div>
<div class="row" style="position:absolute;left:0;right:0;bottom:0;background:{c['cont']};padding:12px 16px 30px">
 <span style="flex:1;font-size:16px">{pl('share_selected_count', 5, lang)}</span>
 <span class="labelL" style="background:{c['primary']};color:{c['onPrimary']};border-radius:999px;padding:10px 24px">{t('next', lang)}</span></div>
<div class="navbar"></div></div>'''


def screen_crop(lang, c):
    # Foto "sul tavolo": la tessera è leggermente ruotata; il riquadro segue esattamente i suoi angoli.
    top, bottom = 104, 770
    cx, cy, cw, ch, angle = W / 2, 430, 300, 189, -5
    a = math.radians(angle)
    corners = []
    for sx, sy in [(-1, -1), (1, -1), (1, 1), (-1, 1)]:
        x, y = sx * cw / 2, sy * ch / 2
        corners.append((cx + x * math.cos(a) - y * math.sin(a), cy + x * math.sin(a) + y * math.cos(a)))
    pts = ' '.join(f'{x:.1f},{y:.1f}' for x, y in corners)
    card = (f'<div style="position:absolute;left:{cx - cw / 2:.1f}px;top:{cy - ch / 2:.1f}px;width:{cw}px;height:{ch}px;'
            f'transform:rotate({angle}deg);box-shadow:0 10px 22px rgba(0,0,0,.45);border-radius:12px">{id_card("front", lang)}</div>')
    scene = (f'<div style="position:absolute;left:0;top:{top}px;width:{W}px;height:{bottom - top}px;'
             f'background:radial-gradient(circle at 30% 25%,#B08B66,#6E5037 75%);overflow:hidden">'
             f'<div style="position:absolute;inset:0;background:repeating-linear-gradient(8deg,rgba(255,255,255,.04) 0 3px,transparent 3px 14px)"></div>'
             f'<div style="position:absolute;left:0;top:{-top}px">{card}</div></div>')
    handles = ''.join(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="11" fill="#fff"/><circle cx="{x:.1f}" cy="{y:.1f}" r="8" fill="#6CB8FF"/>' for x, y in corners)
    quad = ' '.join(f'{"M" if i == 0 else "L"}{x:.1f},{y:.1f}' for i, (x, y) in enumerate(corners)) + 'z'
    overlay = f'''<svg style="position:absolute;left:0;top:0" width="{W}" height="{H}">
<path fill-rule="evenodd" fill="rgba(0,0,0,.6)" d="M0,{top}h{W}v{bottom - top}h-{W}z {quad}"/>
<polygon points="{pts}" fill="none" stroke="#6CB8FF" stroke-width="2"/>{handles}</svg>'''
    return f'''<div class="screen" style="background:#000;color:#fff">{status_bar(dict(LIGHT, onSurface='#fff'))}
<div class="bodyM" style="text-align:center;padding:16px 24px">{t('crop_instructions', lang)}</div>
{scene}{overlay}
<div class="row" style="position:absolute;left:12px;right:12px;bottom:28px;justify-content:space-between">
 <span class="labelL" style="padding:10px 12px">{t('cancel', lang)}</span>
 <span class="row" style="gap:8px"><span class="ib" style="color:#fff">{icon('rotate_right')}</span><span class="ib" style="color:#fff">{icon('fullscreen')}</span></span>
 <span class="row labelL" style="background:#6CB8FF;color:#000;border-radius:999px;height:40px;padding:0 20px 0 16px;gap:6px">{icon('check', 20, '#000')}{t('done', lang)}</span></div>
<div class="navbar" style="background:#fff"></div></div>'''


def screen_privacy(lang, c):
    rows = [('cloud_off', 'privacy_offline_title', 'privacy_offline_text'), ('shield', 'privacy_encrypted_title', 'privacy_encrypted_text'),
            ('screen_lock_portrait', 'privacy_screenshots_title', 'privacy_screenshots_text'), ('lock', 'privacy_autolock_title', 'privacy_autolock_text')]
    privacy = ''.join(f'<div class="row" style="align-items:flex-start;padding:10px 16px"><span style="color:{c["primary"]}">{icon(i, 22)}</span><div style="margin-left:14px"><div style="font-size:14px;font-weight:600;line-height:20px">{t(a, lang)}</div><div class="bodyM muted">{t(b, lang)}</div></div></div>' for i, a, b in rows)

    def chip(label, ic, sel):
        bg = c['secondaryContainer'] if sel else 'transparent'
        border = 'none' if sel else f'1px solid {c["outline"]}'
        return f'<span class="row" style="height:32px;border-radius:8px;background:{bg};border:{border};padding:0 12px 0 8px;gap:6px;font-size:14px;font-weight:600">{icon(ic, 18)}{label}</span>'

    return f'''<div class="screen">{status_bar(c)}
<div class="bar"><span class="ib">{icon('arrow_back')}</span><div class="title">{t('settings_title', lang)}</div></div>
<div class="content">
<div class="section" style="padding-top:4px">{t('settings_updates', lang)}</div>
<div class="card" style="padding:16px;margin-top:8px"><div class="bodyM">{t('updates_text', lang, '1.0.8')}</div>
 <div class="row labelL" style="margin-top:16px;height:40px;border-radius:999px;background:{c['primary']};color:{c['onPrimary']};justify-content:center;gap:8px">{icon('system_update', 18, c['onPrimary'])}{t('updates_button', lang)}</div></div>
<div class="section" style="margin-top:12px">{t('settings_privacy', lang)}</div>
<div class="card" style="padding:8px 0;margin-top:8px">{privacy}</div>
<div class="bodyS muted" style="padding:16px 4px;white-space:pre-line">{t('about_text', lang, '1.0.8')}</div>
</div><div class="navbar"></div></div>'''


def screen_card(lang, c):
    """Una carta a scalare alla cassa, come CardShowScreen in CardScreens.kt."""
    i = 0 if lang == 'en' else 1
    name, _, color, holder, balance = STORE_CARDS[1]
    code, modules = ean13('209900012345')
    m = 2.8  # 7 punti dello schermo a 2.5x: barre nitide
    bars = ''.join(f'<rect x="{k * m:.1f}" y="0" width="{m}" height="130"/>' for k, bit in enumerate(modules) if bit == '1')
    return f'''<div class="screen">{status_bar(c)}
<div class="bar"><span class="ib">{icon('arrow_back')}</span>
 <div style="flex:1;padding-left:4px"><div class="title" style="padding-left:0">{name[i]}</div><div class="sub">{holder}</div></div>
 <span class="ib">{icon('edit')}</span><span class="ib">{icon('delete')}</span></div>
<div class="content" style="padding-top:16px">
<div style="background:#fff;border-radius:24px;overflow:hidden;display:flex;flex-direction:column;align-items:center">
 <div style="width:100%;height:14px;background:{color}"></div>
 <svg style="margin-top:24px" width="{len(modules) * m:.1f}" height="130" shape-rendering="crispEdges">{bars}</svg>
 <div class="titleM mono" style="color:#000;padding:12px 16px;margin:16px 0 12px">{code}</div></div>
<div class="card" style="margin-top:16px;padding:16px">
 <div class="labelM muted">{t('card_balance', lang)}</div>
 <div style="font-size:28px;font-weight:700;line-height:36px">{balance[i]}</div>
 <div class="bodyS muted">{t('card_balance_updated', lang, ('12 Nov 2026', '12 nov 2026')[i])}</div>
 <div class="row" style="gap:12px;margin-top:12px">
  <div class="row labelL" style="flex:1;height:40px;border-radius:999px;background:{c['primary']};color:{c['onPrimary']};justify-content:center;gap:8px">{icon('remove', 24, c['onPrimary'])}{t('card_spend', lang)}</div>
  <div class="btn-outline" style="flex:1">{icon('add')}{t('card_top_up', lang)}</div></div></div>
<div class="card" style="margin-top:16px;padding:4px 0">
 <div class="inforow"><div><div class="l">{t('card_pin', lang)}</div><div class="v mono">4821</div></div><span class="copy">{icon('content_copy')}</span></div>
 <div class="inforow"><div><div class="l">{t('field_expiry', lang)}</div><div class="v">{('31 Dec 2028', '31 dic 2028')[i]}</div></div></div></div>
</div><div class="navbar"></div></div>'''


def phone(img, width):
    return f'''<div style="width:{width}px;border-radius:{width * 0.12}px;background:#0B0F0F;padding:{width * 0.03}px;box-shadow:0 30px 60px rgba(0,0,0,.35)">
<img src="{_img64(img)}" style="width:100%;display:block;border-radius:{width * 0.095}px"></div>'''


def banner(lang, shots):
    title = 'Family Docs' if lang == 'en' else 'Documenti di famiglia'
    tagline = ("All your family's documents, always with you.<br>Encrypted, offline, only on your phone."
               if lang == 'en' else 'I documenti della famiglia, sempre con te.<br>Cifrati, offline, solo sul tuo telefono.')
    chips = (['No servers, no internet', 'Encrypted', 'Simple'] if lang == 'en'
             else ['Nessun server, niente internet', 'Tutto cifrato', 'Facile da usare'])
    chip_icons = ['cloud_off', 'lock', 'check']
    chip_html = ''.join(f'<span class="row" style="gap:8px;background:rgba(255,255,255,.14);border-radius:999px;padding:8px 16px;font-size:17px;font-weight:600">{icon(i, 20, "#fff")}{ch}</span>' for i, ch in zip(chip_icons, chips))
    return f'''<div style="width:1280px;height:640px;position:relative;overflow:hidden;background:linear-gradient(130deg,#0B3D6E,#1A73C8 45%,#35A0E8);color:#fff;font-family:Jakarta">
<div style="position:absolute;right:-120px;top:-160px;width:560px;height:560px;border-radius:50%;background:rgba(255,255,255,.06)"></div>
<div style="position:absolute;left:72px;top:96px;width:600px">
 <div class="row" style="gap:18px">{app_icon(76)}<div style="font-size:46px;font-weight:800;line-height:52px">{title}</div></div>
 <div style="font-size:24px;line-height:36px;font-weight:500;margin-top:28px;opacity:.95">{tagline}</div>
 <div style="display:flex;flex-wrap:wrap;gap:12px;margin-top:36px">{chip_html}</div>
 <div style="margin-top:40px;font-size:16px;opacity:.75">Android · open source · GPLv3</div>
</div>
<div style="position:absolute;left:690px;top:70px;transform:rotate(-6deg)">{phone(shots[1], 250)}</div>
<div style="position:absolute;left:930px;top:40px;transform:rotate(5deg)">{phone(shots[0], 270)}</div>
</div>'''


def main():
    from playwright.sync_api import sync_playwright
    screens = [
        ('01-home', screen_home, LIGHT), ('02-document', screen_document, LIGHT), ('03-person', screen_person, LIGHT),
        ('04-share', screen_share, LIGHT), ('05-crop', screen_crop, LIGHT), ('06-privacy', screen_privacy, LIGHT),
        ('07-home-dark', lambda lang, c: screen_home(lang, c, True), DARK),
        ('08-card', screen_card, LIGHT),
    ]
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=CHROME)
        page = browser.new_page(viewport={'width': W, 'height': H}, device_scale_factor=2.5)
        for lang in ('en', 'it'):
            out = os.path.join(OUT, lang)
            os.makedirs(out, exist_ok=True)
            for name, fn, colors in screens:
                html = f'<html><head><meta charset="utf-8"><style>{css(colors)}</style></head><body>{fn(lang, colors)}</body></html>'
                page.set_content(html, wait_until='load')
                page.evaluate('document.fonts.ready')
                page.wait_for_timeout(150)
                page.screenshot(path=os.path.join(out, name + '.png'))
            # Banner (anteprima per i social e per il README)
            bpage = browser.new_page(viewport={'width': 1280, 'height': 640}, device_scale_factor=1.5)
            shots = [os.path.join(out, '01-home.png'), os.path.join(out, '02-document.png')]
            bpage.set_content(f'<html><head><meta charset="utf-8"><style>{css(LIGHT)}</style></head><body>{banner(lang, shots)}</body></html>', wait_until='load')
            bpage.evaluate('document.fonts.ready')
            bpage.wait_for_timeout(300)
            bpage.screenshot(path=os.path.join(OUT, f'banner-{lang}.png'))
            bpage.close()
        browser.close()
    print('ok')


if __name__ == '__main__':
    main()
