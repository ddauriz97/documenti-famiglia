"""Crea le immagini di prova dei test (documenti inventati): app/src/test/resources/mrz/*.gz"""
import gzip, os, random, struct
import cv2
import numpy as np
import foto

DEST = os.path.join(os.path.dirname(__file__), '..', '..', 'app', 'src', 'test', 'resources', 'mrz')
pad = lambda s, n: s.ljust(n, '<')
LINES = {
    'passport': ('PASSPORT', [pad('P<ITADE<LUCA<<MARIA<ANNA', 44), 'YA12345676ITA8503046F3107221' + '<' * 14 + '04']),
    'card': ('CARD', [pad('C<ITACA12345AB8', 30), pad('8503046F3107221ITA', 29) + '0', pad('DE<LUCA<<MARIA<ANNA', 30)]),
    'front': ('CARD', []),
}
for seed, (name, (kind, lines)) in enumerate(LINES.items()):
    r = random.Random(seed + 11)
    rs = np.random.RandomState(seed)
    page = cv2.cvtColor(foto.page(r, rs, kind, lines).astype(np.float32), cv2.COLOR_BGR2GRAY)
    h, w = page.shape
    W = 1000
    H = int(W * h / w * 1.05)
    corners = np.float32([[30, 25], [W - 25, 45], [W - 40, H - 30], [20, H - 45]])
    m = cv2.getPerspectiveTransform(np.float32([[0, 0], [w, 0], [w, h], [0, h]]), corners)
    photo = cv2.warpPerspective(cv2.GaussianBlur(page, (0, 0), 1.2), m, (W, H), borderValue=90)
    photo = cv2.GaussianBlur(photo, (0, 0), 0.9) * 0.8 + rs.normal(0, 2, (H, W))
    data = (np.clip(photo, 0, 255) / 12).round().astype(np.uint8) * 12  # meno toni, file più piccoli
    with open(os.path.join(DEST, name + '.gz'), 'wb') as out:
        out.write(gzip.compress(struct.pack('>ii', W, H) + data.tobytes(), 9, mtime=0))
