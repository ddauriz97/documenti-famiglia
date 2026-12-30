"""Genera values/strings.xml (inglese) e values-it/strings.xml (italiano) dalle tabelle strings_part*.py."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
import strings_part1, strings_part2, strings_part3, strings_part4  # noqa: F401  (registrano i testi)
from strings_part1 import S, P

def esc(t):
    t = t.replace('\\', '\\\\').replace("'", "\\'").replace('"', '\\"').replace('\n', '\\n')
    t = t.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    if t.startswith('@') or t.startswith('?'):
        t = '\\' + t
    return t

root = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res')
for idx, folder in ((0, 'values'), (1, 'values-it')):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', '<!-- Generato da tools/make_strings.py: modifica le tabelle lì. -->', '<resources>']
    for k, v in S.items():
        fmt = '' if '%' in v[idx] else ''
        lines.append(f'    <string name="{k}">{esc(v[idx])}</string>')
    for k, (one, other) in P.items():
        lines.append(f'    <plurals name="{k}">')
        lines.append(f'        <item quantity="one">{esc(one[idx])}</item>')
        lines.append(f'        <item quantity="other">{esc(other[idx])}</item>')
        lines.append('    </plurals>')
    lines.append('</resources>')
    os.makedirs(os.path.join(root, folder), exist_ok=True)
    with open(os.path.join(root, folder, 'strings.xml'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines) + '\n')
print(len(S), 'stringhe,', len(P), 'plurali')
