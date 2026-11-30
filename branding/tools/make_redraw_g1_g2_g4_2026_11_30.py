"""Cuts the 2nd round of redraw sheets (new look), same drawable names/counts as before, so no Kotlin change:
  G1 (7 cells)  -> r_g_00..r_g_06   (640x640)   [r_g_07 keeps the old picture]
  G2 (8 cells)  -> r_h3_0..7        (611x612)
  G4 (8 cells)  -> r_e2_0..7        (384x384)
All cells of a sheet are cut with the SAME window (union box of every cell) and one scale, so positions/sizes stay steady between frames.
The caption under each cell is skipped. Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_cobra_cap_beads_2026_11_29 import cut  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
SHEETS = [('G1-wise-idle-7-582343.jpg', 'r_g_%02d', 7), ('G2-wise-hits-small-8-582344.jpg', 'r_h3_%d', 8), ('G4-drop-dragon-8-582346.jpg', 'r_e2_%d', 8),
          ('G5-chapter-sleep-6-582347.jpg', ['r_cs_b0', 'r_cs_b1', 'r_cs_b2', 'r_cs_b3', 'r_cs_b4', 'r_cs_s4'], 6)]  # chapter sleep
COLS, ROWS, BAND = 4, 2, 34

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    for f, pat, n in SHEETS:
        im = np.asarray(Image.open(D + f).convert('RGB'))
        h, w, _ = im.shape
        cw, ch = w / COLS, h / ROWS
        cells = []
        for i in range(n):
            r, c = divmod(i, COLS)
            x0, x1 = round(c * cw) + 14, round((c + 1) * cw) - 14
            y0, y1 = round(r * ch) + 14, round((r + 1) * ch) - BAND
            cells.append(cut(im[y0:y1, x0:x1]))
        box = None
        for a in cells:
            ys, xs = np.nonzero(a[..., 3] > 8)
            b = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
            box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
        for i, a in enumerate(cells):
            name = pat[i] if isinstance(pat, list) else pat % i
            W, H = Image.open(OUT + name + '.webp').size if os.path.exists(OUT + name + '.webp') else (640, 640)
            pic = Image.fromarray(a, 'RGBA').crop(box)
            k = min(W / pic.width, H / pic.height) * 0.97
            pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
            cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
            cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
            cv.save(CUTS + name + '.png')
            cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
            print(name, cv.size)
