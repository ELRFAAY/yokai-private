"""Round 8: G15 (combo shield / boost icons, sheet 583812, 3x2) -> new files `r_cb_shield_on, r_cb_shield_used, r_cb_combo, r_cb_boost` (256x256 icons, centred)
and `r_cb_cobra_shield, r_cb_cobra_boost` (384x384, bottom aligned). Captions under the cells are skipped. Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_cobra_cap_beads_2026_11_29 import cut  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
NAMES = [('r_cb_shield_on', 256, True), ('r_cb_shield_used', 256, True), ('r_cb_combo', 256, True),
         ('r_cb_boost', 256, True), ('r_cb_cobra_shield', 384, False), ('r_cb_cobra_boost', 384, False)]

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G15-combo-shield-boost-6-583812.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 3, h / 2
    for i, (name, S, centre) in enumerate(NAMES):
        r, c = divmod(i, 3)
        x0, x1 = round(c * cw) + 6, round((c + 1) * cw) - 6
        y0, y1 = round(r * ch) + 6, round((r + 1) * ch) - 44
        a = cut(im[y0:y1, x0:x1])
        ys, xs = np.nonzero(a[..., 3] > 8)
        pic = Image.fromarray(a, 'RGBA').crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
        k = S * 0.96 / max(pic.width, pic.height)
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((S - pic.width) // 2, (S - pic.height) // 2 if centre else S - pic.height))
        cv.save(CUTS + name + '.png')
        cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, pic.size)
