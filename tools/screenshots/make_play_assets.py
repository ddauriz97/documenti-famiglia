"""
Immagini per la scheda del Google Play Store, partendo dalle schermate del README.

Uso: python3 tools/screenshots/make_screenshots.py && python3 tools/screenshots/make_play_assets.py
Crea in docs/play/:
  icon-512.png               icona 512x512 (Play applica da solo gli angoli arrotondati)
  {it,en}/feature-1024x500.png  immagine in evidenza
  {it,en}/phone-0N.png       schermate 1080x1920 con didascalia
"""
import os

import make_screenshots as ms

OUT = os.path.join(ms.ROOT, 'docs', 'play')

CAPTIONS = {
    '01-home': ('All your family\'s documents, in one place', 'Tutti i documenti di famiglia, in un posto solo'),
    '02-document': ('Front, back and expiry date always at hand', 'Fronte, retro e scadenza sempre a portata di mano'),
    '08-card': ('Store cards ready at the checkout', 'Le tessere dei negozi pronte alla cassa'),
    '04-share': ('Share several documents as one PDF', 'Condividi più documenti in un unico PDF'),
    '03-person': ('ID numbers, health info and emergency contacts', 'Codici, dati sanitari e contatti di emergenza'),
    '05-crop': ('Crop the photo of a document in seconds', 'Ritaglia la foto di un documento in un attimo'),
    '06-privacy': ('Encrypted and offline: nothing leaves your phone', 'Cifrato e offline: niente esce dal telefono'),
    '07-home-dark': ('Light or dark, as you like', 'Chiaro o scuro, come preferisci'),
}

BG = 'linear-gradient(160deg,#0B3D6E,#1A73C8 55%,#35A0E8)'


def icon_square(size):
    svg = ms.app_icon(size).replace('rx="20"', 'rx="0"')
    return svg


def phone_shot(lang, name):
    caption = CAPTIONS[name][0 if lang == 'en' else 1]
    img = os.path.join(ms.OUT, lang, name + '.png')
    return f'''<div style="width:432px;height:768px;position:relative;overflow:hidden;background:{BG};font-family:Jakarta;color:#fff">
<div style="position:absolute;right:-90px;top:-110px;width:320px;height:320px;border-radius:50%;background:rgba(255,255,255,.07)"></div>
<div style="position:absolute;left:28px;right:28px;top:38px;font-size:27px;line-height:34px;font-weight:800;text-align:center">{caption}</div>
<div style="position:absolute;left:66px;top:150px">{ms.phone(img, 300)}</div>
</div>'''


def feature(lang):
    title = 'Family Docs' if lang == 'en' else 'Documenti di famiglia'
    tagline = ('Your family\'s documents, encrypted and offline.' if lang == 'en'
               else 'I documenti della famiglia, cifrati e offline.')
    shots = [os.path.join(ms.OUT, lang, '01-home.png'), os.path.join(ms.OUT, lang, '02-document.png')]
    return f'''<div style="width:1024px;height:500px;position:relative;overflow:hidden;background:linear-gradient(130deg,#0B3D6E,#1A73C8 45%,#35A0E8);color:#fff;font-family:Jakarta">
<div style="position:absolute;right:-100px;top:-140px;width:460px;height:460px;border-radius:50%;background:rgba(255,255,255,.06)"></div>
<div style="position:absolute;left:60px;top:0;bottom:0;width:520px;display:flex;flex-direction:column;justify-content:center">
 <div class="row" style="gap:16px">{ms.app_icon(68)}<div style="font-size:40px;font-weight:800;line-height:46px">{title}</div></div>
 <div style="font-size:24px;line-height:34px;font-weight:600;margin-top:24px;opacity:.95">{tagline}</div>
</div>
<div style="position:absolute;left:600px;top:60px;transform:rotate(-6deg)">{ms.phone(shots[1], 190)}</div>
<div style="position:absolute;left:790px;top:36px;transform:rotate(5deg)">{ms.phone(shots[0], 205)}</div>
</div>'''


def main():
    from playwright.sync_api import sync_playwright
    os.makedirs(OUT, exist_ok=True)
    head = f'<html><head><meta charset="utf-8"><style>{ms.css(ms.LIGHT)} body{{margin:0}}</style></head><body>'
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=ms.CHROME)

        def render(html, w, h, scale, path):
            page = browser.new_page(viewport={'width': w, 'height': h}, device_scale_factor=scale)
            page.set_content(head + html + '</body></html>', wait_until='load')
            page.evaluate('document.fonts.ready')
            page.wait_for_timeout(300)
            page.screenshot(path=path)
            page.close()

        render(f'<div style="width:512px;height:512px">{icon_square(512)}</div>', 512, 512, 1,
               os.path.join(OUT, 'icon-512.png'))
        for lang in ('en', 'it'):
            out = os.path.join(OUT, lang)
            os.makedirs(out, exist_ok=True)
            render(feature(lang), 1024, 500, 1, os.path.join(out, 'feature-1024x500.png'))
            for i, name in enumerate(CAPTIONS, 1):
                render(phone_shot(lang, name), 432, 768, 2.5, os.path.join(out, f'phone-{i:02d}.png'))
        browser.close()
    print('ok')


if __name__ == '__main__':
    main()
