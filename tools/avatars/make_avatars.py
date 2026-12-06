"""Avatar preimpostati: disegnati qui con forme semplici e convertiti in VectorDrawable Android.

Uso: python3 tools/avatars/make_avatars.py [--preview percorso.html]
Ogni avatar è un quadrato 100x100 con sfondo pieno; nell'app viene ritagliato a cerchio.
Forme: ('c', cx, cy, r, colore), ('e', cx, cy, rx, ry, colore, rotazione),
('p', percorso, colore), ('s', percorso, colore, spessore), ('r', x, y, w, h, raggio, colore).
Un colore può avere l'opacità come '#RRGGBB@0.5'.
"""
import math
import os
import sys

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'app', 'src', 'main', 'res', 'drawable')

INK = '#2B2A33'
CHEEK = '#FF8FA3@0.45'


def eyes(x1, x2, y, rx=3.2, ry=3.8):
    out = []
    for x in (x1, x2):
        out += [('e', x, y, rx, ry, INK, 0), ('c', x + 1.1, y - 1.3, 1.1, '#FFFFFF')]
    return out


def cheeks(x1, x2, y, rx=4.5, ry=2.8):
    return [('e', x1, y, rx, ry, CHEEK, 0), ('e', x2, y, rx, ry, CHEEK, 0)]


def smile(x, y, w=5, color=INK, width=1.7):
    return [('s', f'M{x},{y} Q{x - w * 0.5},{y + 4} {x - w},{y + 2}', color, width),
            ('s', f'M{x},{y} Q{x + w * 0.5},{y + 4} {x + w},{y + 2}', color, width)]


def spikes(cx, cy, r1, r2, a0, a1, n):
    pts = []
    for i in range(n * 2 + 1):
        a = math.radians(a0 + (a1 - a0) * i / (n * 2))
        r = r1 if i % 2 == 0 else r2
        pts.append((cx + r * math.cos(a), cy - r * math.sin(a)))
    return 'M' + ' L'.join(f'{x:.1f},{y:.1f}' for x, y in pts) + f' L{cx},{cy} Z'


def wheel(x, y, r):
    return [('c', x, y, r, '#2E3440'), ('c', x, y, r * 0.45, '#C9CED6'), ('c', x, y, r * 0.15, '#2E3440')]


def shadow(y, rx=38):
    return [('e', 50, y, rx, 3, '#000000@0.10', 0)]


A = {}

A['cat'] = ('#DCE6F5', [
    ('p', 'M23,42 L27,13 L47,30 Z', '#8C93A8'), ('p', 'M77,42 L73,13 L53,30 Z', '#8C93A8'),
    ('p', 'M29,34 L30.5,21 L40,30 Z', '#F4A6B8'), ('p', 'M71,34 L69.5,21 L60,30 Z', '#F4A6B8'),
    ('e', 50, 55, 31, 26, '#8C93A8', 0),
    ('p', 'M46,29 L54,29 L52,38 L48,38 Z', '#6F7690'), ('p', 'M36,32 L41,30 L42,37 Z', '#6F7690'),
    ('p', 'M64,32 L59,30 L58,37 Z', '#6F7690'),
    ('e', 50, 65, 13, 9, '#C9CEDB', 0),
    *eyes(39, 61, 52, 3.4, 4.4), *cheeks(30, 70, 62),
    ('p', 'M46.5,60.5 L53.5,60.5 L50,64.5 Z', '#F28AA0'), *smile(50, 64.5),
    ('s', 'M31,61 L17,58', '#5C6275', 1.2), ('s', 'M31,65 L17,67', '#5C6275', 1.2),
    ('s', 'M69,61 L83,58', '#5C6275', 1.2), ('s', 'M69,65 L83,67', '#5C6275', 1.2),
])

A['dog'] = ('#F5E6D3', [
    ('e', 24, 50, 9.5, 19, '#8A5A33', 18), ('e', 76, 50, 9.5, 19, '#8A5A33', -18),
    ('e', 50, 52, 27, 28, '#D9A066', 0),
    ('e', 61, 46, 9, 9.5, '#B97E45', 0),
    ('e', 50, 66, 15.5, 11, '#F5DDBF', 0),
    *eyes(40, 60, 47),
    ('p', 'M47,68 Q50,78 53,68 Z', '#F07C8E'),
    ('e', 50, 59.5, 5.5, 4, INK, 0), *smile(50, 63.5, 6),
])

A['fox'] = ('#FFE1C9', [
    ('p', 'M19,42 L22,9 L43,28 Z', '#E8742B'), ('p', 'M81,42 L78,9 L57,28 Z', '#E8742B'),
    ('p', 'M25,33 L26.5,17 L37,27 Z', '#5A3426'), ('p', 'M75,33 L73.5,17 L63,27 Z', '#5A3426'),
    ('p', 'M14,42 C16,28 32,24 50,24 C68,24 84,28 86,42 C86,58 68,74 50,81 C32,74 14,58 14,42 Z', '#E8742B'),
    ('p', 'M14,45 C26,51 38,53 50,61 C62,53 74,51 86,45 C82,62 66,76 50,81 C34,76 18,62 14,45 Z', '#FFF6EE'),
    *eyes(37, 63, 46, 3.2, 4.2),
    ('e', 50, 70, 4.6, 3.4, INK, 0),
])

A['bear'] = ('#E9DCCB', [
    ('c', 27, 31, 11, '#9C6338'), ('c', 73, 31, 11, '#9C6338'),
    ('c', 27, 31, 6, '#D9A47A'), ('c', 73, 31, 6, '#D9A47A'),
    ('e', 50, 55, 30, 27, '#9C6338', 0),
    ('e', 50, 65, 14, 10.5, '#E2BB93', 0),
    *eyes(38.5, 61.5, 50), *cheeks(29, 71, 60),
    ('e', 50, 60, 5.5, 3.8, INK, 0), *smile(50, 63.5),
])

A['panda'] = ('#D8F0E0', [
    ('c', 26, 31, 10.5, INK), ('c', 74, 31, 10.5, INK),
    ('e', 50, 55, 31, 27, '#FFFFFF', 0),
    ('e', 38, 52, 7, 10, INK, 35), ('e', 62, 52, 7, 10, INK, -35),
    ('c', 39, 51, 3, '#FFFFFF'), ('c', 61, 51, 3, '#FFFFFF'),
    ('c', 39.4, 51.4, 1.7, INK), ('c', 60.6, 51.4, 1.7, INK),
    *cheeks(29, 71, 63),
    ('e', 50, 62, 4.8, 3.3, INK, 0), *smile(50, 65.3),
])

A['rabbit'] = ('#F8DDE6', [
    ('e', 38, 24, 7.5, 21, '#F2EEF3', -10), ('e', 62, 24, 7.5, 21, '#F2EEF3', 10),
    ('e', 38, 25, 3.6, 14, '#F6B3C6', -10), ('e', 62, 25, 3.6, 14, '#F6B3C6', 10),
    ('e', 50, 61, 27, 24, '#F2EEF3', 0),
    *eyes(40.5, 59.5, 57), *cheeks(31, 69, 66),
    ('p', 'M47,63 L53,63 L50,66.5 Z', '#F28AA0'), *smile(50, 66.5, 4.5),
    ('r', 47.6, 68.2, 4.8, 5, 1, '#FFFFFF'), ('s', 'M50,68.5 L50,73', '#D7CFDA', 0.8),
])

A['owl'] = ('#E2E0F5', [
    ('p', 'M23,36 L20,12 L40,27 Z', '#A9744A'), ('p', 'M77,36 L80,12 L60,27 Z', '#A9744A'),
    ('e', 50, 57, 31, 31, '#A9744A', 0),
    ('e', 50, 72, 18, 14, '#C99668', 0),
    ('c', 38, 50, 12, '#F4E3CC'), ('c', 62, 50, 12, '#F4E3CC'),
    ('c', 38, 50, 5.5, INK), ('c', 62, 50, 5.5, INK),
    ('c', 39.6, 48.2, 1.7, '#FFFFFF'), ('c', 63.6, 48.2, 1.7, '#FFFFFF'),
    ('p', 'M46,58 L54,58 L50,66 Z', '#F0A23B'),
    ('s', 'M41,73 q3,3 6,0', '#A9744A', 1.6), ('s', 'M53,73 q3,3 6,0', '#A9744A', 1.6),
    ('s', 'M47,79 q3,3 6,0', '#A9744A', 1.6),
])

A['penguin'] = ('#CFE8F7', [
    ('e', 50, 55, 30, 29, '#2E3440', 0),
    ('e', 41, 58, 12, 15, '#FFFFFF', 0), ('e', 59, 58, 12, 15, '#FFFFFF', 0),
    ('e', 50, 68, 16, 12, '#FFFFFF', 0),
    *eyes(42, 58, 55), *cheeks(34, 66, 64, 4, 2.5),
    ('e', 50, 63, 6.5, 3.6, '#F59E2C', 0), ('s', 'M44.5,63 L55.5,63', '#D9822B', 1),
])

mane = [('c', 50 + 33 * math.cos(math.radians(a)), 53 + 33 * math.sin(math.radians(a)), 10, '#D9822B')
        for a in range(0, 360, 30)]
A['lion'] = ('#FFF0C2', [
    ('c', 50, 53, 35, '#D9822B'), *mane,
    ('c', 31, 33, 7, '#F6C55A'), ('c', 69, 33, 7, '#F6C55A'),
    ('c', 31, 33, 3.5, '#E8A13E'), ('c', 69, 33, 3.5, '#E8A13E'),
    ('c', 50, 55, 25, '#F6C55A'),
    ('e', 50, 64, 11.5, 8.5, '#FBE3A8', 0),
    *eyes(41, 59, 51), *cheeks(33, 67, 61, 4, 2.5),
    ('p', 'M45,58.5 L55,58.5 Q50,65 45,58.5 Z', '#7A4A2A'), *smile(50, 63, 5, '#7A4A2A'),
])

A['koala'] = ('#E3EBE5', [
    ('c', 24, 39, 15, '#9AA3AD'), ('c', 76, 39, 15, '#9AA3AD'),
    ('c', 24, 40, 8.5, '#EEF1F3'), ('c', 76, 40, 8.5, '#EEF1F3'),
    ('e', 50, 57, 28, 26, '#9AA3AD', 0),
    *eyes(37, 63, 52), *cheeks(32, 68, 63),
    ('e', 50, 61, 7.5, 9.5, '#3A3F4A', 0), ('c', 47.5, 56.5, 1.6, '#FFFFFF@0.5'),
    ('s', 'M45,73 Q50,76 55,73', INK, 1.6),
])

A['frog'] = ('#E5F4CF', [
    ('c', 34, 40, 11.5, '#7CC45A'), ('c', 66, 40, 11.5, '#7CC45A'),
    ('e', 50, 61, 33, 22, '#7CC45A', 0),
    ('c', 34, 39, 7.5, '#FFFFFF'), ('c', 66, 39, 7.5, '#FFFFFF'),
    ('c', 35, 40, 4, INK), ('c', 65, 40, 4, INK),
    ('c', 36.3, 38.5, 1.3, '#FFFFFF'), ('c', 66.3, 38.5, 1.3, '#FFFFFF'),
    ('c', 46, 55, 1.3, '#2E5A24'), ('c', 54, 55, 1.3, '#2E5A24'),
    *cheeks(27, 73, 66, 5, 3),
    ('s', 'M31,63 Q50,79 69,63', '#2E5A24', 2.4),
])

A['hedgehog'] = ('#F3E6DA', [
    ('p', spikes(50, 58, 39, 29, 175, 5, 9), '#8B5E3C'),
    ('e', 50, 58, 29, 24, '#8B5E3C', 0),
    ('c', 31, 45, 5.5, '#E5BD92'), ('c', 69, 45, 5.5, '#E5BD92'),
    ('e', 50, 63, 21, 17, '#F1D3B0', 0),
    *eyes(42, 58, 58, 2.9, 3.5), *cheeks(35, 65, 66, 3.8, 2.4),
    ('c', 50, 66, 3.8, INK), ('s', 'M46.5,71.5 Q50,74.5 53.5,71.5', INK, 1.5),
])

# Veicoli (vista di lato)
A['car'] = ('#DCE9F8', [
    *shadow(73),
    ('p', 'M13,63 L13,55 Q13,50 18,49 L28,47 L37,36 Q39,33 43,33 L62,33 Q66,33 69,36 L78,47 '
          'L84,48.5 Q88,49.5 88,55 L88,63 Q88,65 86,65 L15,65 Q13,65 13,63 Z', '#E2574C'),
    ('p', 'M53,37 L63,37 Q65,37 66.5,39 L72,47 L53,47 Z', '#CFE8F7'),
    ('p', 'M33,47 L40,39 Q41.5,37 44,37 L49,37 L49,47 Z', '#CFE8F7'),
    ('r', 49, 50, 6, 1.6, 0.8, '#B93E35'), ('r', 66, 50, 6, 1.6, 0.8, '#B93E35'),
    ('e', 85.5, 53, 2, 1.6, '#FFE08A', 0), ('r', 13, 52, 3, 3, 1, '#FF8A80'),
    *wheel(30, 65, 8), *wheel(71, 65, 8),
])

A['motorbike'] = ('#FCE3D9', [
    *shadow(76),
    ('s', 'M27,65 L44,56 L60,58', '#3B4252', 3.5),
    ('s', 'M75,65 L66,40', '#8A93A0', 3.2), ('s', 'M62,38 L70,40', '#2E3440', 3),
    ('s', 'M36,66 L20,61', '#8A93A0', 3),
    ('r', 44, 54, 15, 11, 2.5, '#8A93A0'),
    ('p', 'M40,50 Q43,41 56,41 L65,44 L60,54 L42,56 Z', '#3D8FC7'),
    ('s', 'M31,51 L27,65', '#3B4252', 3.5),
    ('p', 'M24,48 Q28,43 42,45 L42,51 L26,52 Z', '#2E3440'),
    ('c', 69, 46, 3.3, '#FFE08A'),
    *wheel(27, 65, 11), *wheel(75, 65, 11),
])

A['scooter'] = ('#DDF2DC', [
    *shadow(76),
    ('p', 'M16,66 Q14,51 28,48 L50,48 Q53,48 53,51 L53,61 L62,61 L66,36 L71,36 L71,61 '
          'Q79,62 81,67 Z', '#6DBB71'),
    ('p', 'M22,45 Q24,40 34,40 L46,41 Q48,41 47,44 L46,47 L23,48 Z', '#2E3440'),
    ('s', 'M63,31 L75,33', '#2E3440', 3), ('c', 72.5, 41, 2.6, '#FFE08A'),
    ('r', 24, 53, 18, 2, 1, '#FFFFFF@0.6'),
    ('p', 'M65,61 Q74,55 83,61 L83,64 Q74,59 65,64 Z', '#5AA75E'),
    *wheel(27, 68, 8.5), *wheel(74, 68, 8.5),
])

A['van'] = ('#FFF1C9', [
    *shadow(74),
    ('p', 'M11,64 L11,32 Q11,27 16,27 L63,27 Q67,27 69.5,30 L81,45 Q88,47 88,53 L88,64 '
          'Q88,66 86,66 L13,66 Q11,66 11,64 Z', '#F5B841'),
    ('p', 'M65,32 L77,46 L65,46 Z', '#CFE8F7'),
    ('r', 18, 33, 40, 9, 2, '#CFE8F7'),
    ('r', 11, 50, 77, 3, 0, '#FFFFFF@0.75'), ('s', 'M62,30 L62,64', '#D99A2B', 1.2),
    ('e', 86, 54, 1.8, 1.6, '#FFFFFF', 0),
    *wheel(28, 66, 8), *wheel(71, 66, 8),
])

A['camper'] = ('#D4ECF7', [
    *shadow(74),
    ('p', 'M9,64 L9,30 Q9,24 15,24 L72,24 Q77,24 77,29 L77,36 L82,46 Q88,48 88,54 L88,64 '
          'Q88,66 86,66 L11,66 Q9,66 9,64 Z', '#FAFAFA'),
    ('p', 'M64,38 L77,38 L82,47 L64,47 Z', '#CFE8F7'),
    ('r', 16, 33, 14, 10, 2, '#CFE8F7'), ('r', 35, 33, 14, 10, 2, '#CFE8F7'),
    ('r', 9, 52, 79, 4, 0, '#3D8FC7'), ('r', 9, 57, 79, 1.6, 0, '#F28A6B'),
    ('r', 52, 33, 8, 20, 1.5, '#E1E6EC'),
    *wheel(26, 66, 8), *wheel(72, 66, 8),
])

A['sailboat'] = ('#D4ECF7', [
    ('s', 'M50,16 L50,63', '#5B4636', 2.2),
    ('p', 'M52.5,19 L52.5,59 L80,59 Z', '#FFFFFF'),
    ('p', 'M47.5,26 L47.5,59 L24,59 Z', '#F28A6B'),
    ('p', 'M14,63 L86,63 Q82,74 73,76 L27,76 Q18,74 14,63 Z', '#2E5E9E'),
    ('r', 14, 63, 72, 2.4, 0, '#FFFFFF@0.85'),
    ('s', 'M10,82 q5,-3 10,0 t10,0 t10,0 t10,0 t10,0 t10,0 t10,0 t10,0', '#3D8FC7', 2),
])

# Aggiustamenti di scala e posizione (scala, spostamento verticale) per stare bene nel cerchio.
FIT = {'fox': (0.93, 5), 'rabbit': (0.92, 5), 'owl': (0.95, 3), 'lion': (0.97, 0),
       'car': (1.08, -6), 'motorbike': (1.12, -6), 'scooter': (1.14, -7), 'van': (1.06, -5),
       'camper': (1.05, -5), 'sailboat': (1.04, -3)}

ORDER_PEOPLE = ['fox', 'cat', 'dog', 'bear', 'panda', 'rabbit', 'owl', 'penguin', 'lion', 'koala', 'frog', 'hedgehog']
ORDER_VEHICLES = ['car', 'motorbike', 'scooter', 'van', 'camper', 'sailboat']


def color(c):
    if '@' in c:
        c, a = c.split('@')
        return c, float(a)
    return c, 1.0


def ellipse_d(cx, cy, rx, ry):
    return (f'M{cx - rx:.2f},{cy:.2f} a{rx:.2f},{ry:.2f} 0 1,0 {2 * rx:.2f},0 '
            f'a{rx:.2f},{ry:.2f} 0 1,0 {-2 * rx:.2f},0 Z')


def rect_d(x, y, w, h, r):
    if r <= 0:
        return f'M{x},{y} h{w} v{h} h{-w} Z'
    return (f'M{x + r},{y} h{w - 2 * r} a{r},{r} 0 0,1 {r},{r} v{h - 2 * r} a{r},{r} 0 0,1 {-r},{r} '
            f'h{-(w - 2 * r)} a{r},{r} 0 0,1 {-r},{-r} v{-(h - 2 * r)} a{r},{r} 0 0,1 {r},{-r} Z')


def shapes(items):
    """Restituisce (percorso, riempimento, tratto, spessore, rotazione, cx, cy)."""
    for it in items:
        k = it[0]
        if k == 'c':
            _, cx, cy, r, c = it
            yield ellipse_d(cx, cy, r, r), c, None, 0, 0, cx, cy
        elif k == 'e':
            _, cx, cy, rx, ry, c, rot = it
            yield ellipse_d(cx, cy, rx, ry), c, None, 0, rot, cx, cy
        elif k == 'p':
            yield it[1], it[2], None, 0, 0, 0, 0
        elif k == 's':
            yield it[1], None, it[2], it[3], 0, 0, 0
        elif k == 'r':
            _, x, y, w, h, r, c = it
            yield rect_d(x, y, w, h, r), c, None, 0, 0, 0, 0


def to_svg(name, size=None):
    bg, items = A[name]
    body = [f'<rect width="100" height="100" fill="{bg}"/>']
    sc, dy = FIT.get(name, (1, 0))
    body.append(f'<g transform="translate(50 {50 + dy}) scale({sc}) translate(-50 -50)">')
    for d, fill, stroke, sw, rot, cx, cy in shapes(items):
        if fill:
            c, a = color(fill)
            attrs = f'fill="{c}" fill-opacity="{a}"'
        else:
            c, a = color(stroke)
            attrs = f'fill="none" stroke="{c}" stroke-opacity="{a}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"'
        tr = f' transform="rotate({rot} {cx} {cy})"' if rot else ''
        body.append(f'<path d="{d}" {attrs}{tr}/>')
    body.append('</g>')
    s = f' width="{size}" height="{size}"' if size else ''
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"{s}>' + ''.join(body) + '</svg>'


def argb(c):
    c, a = color(c)
    return '#%02X%s' % (round(a * 255), c[1:].upper())


def to_vector(name):
    bg, items = A[name]
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<!-- Generato da tools/avatars/make_avatars.py: non modificare a mano. -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             '    android:width="100dp" android:height="100dp"',
             '    android:viewportWidth="100" android:viewportHeight="100">',
             f'    <path android:fillColor="{bg}" android:pathData="M0,0 h100 v100 h-100 Z" />']
    sc, dy = FIT.get(name, (1, 0))
    lines.append(f'    <group android:scaleX="{sc}" android:scaleY="{sc}" android:pivotX="50" android:pivotY="50" android:translateY="{dy}">')
    for d, fill, stroke, sw, rot, cx, cy in shapes(items):
        if fill:
            p = f'<path android:fillColor="{argb(fill)}" android:pathData="{d}" />'
        else:
            p = (f'<path android:strokeColor="{argb(stroke)}" android:strokeWidth="{sw}" '
                 f'android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{d}" />')
        if rot:
            lines.append(f'    <group android:rotation="{rot}" android:pivotX="{cx}" android:pivotY="{cy}">')
            lines.append('        ' + p)
            lines.append('    </group>')
        else:
            lines.append('    ' + p)
    lines.append('    </group>')
    lines.append('</vector>')
    return '\n'.join(lines) + '\n'


if __name__ == '__main__':
    for name in A:
        with open(os.path.join(OUT, f'avatar_{name}.xml'), 'w') as f:
            f.write(to_vector(name))
    if '--preview' in sys.argv:
        path = sys.argv[sys.argv.index('--preview') + 1]
        cells = ''.join(
            f'<div style="text-align:center;font:13px sans-serif"><div style="width:120px;height:120px;border-radius:50%;overflow:hidden">'
            f'{to_svg(n, 120)}</div>{n}</div>' for n in ORDER_PEOPLE + ORDER_VEHICLES)
        small = ''.join(f'<div style="width:44px;height:44px;border-radius:50%;overflow:hidden">{to_svg(n, 44)}</div>'
                        for n in ORDER_PEOPLE + ORDER_VEHICLES)
        with open(path, 'w') as f:
            f.write(f'<html><body style="margin:20px;background:#F8F9FF"><div style="display:grid;grid-template-columns:repeat(6,140px);gap:14px">{cells}</div>'
                    f'<div style="display:flex;gap:10px;margin-top:20px">{small}</div></body></html>')
    print(len(A), 'avatar')
