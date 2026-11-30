"""Cuts the owner's redraw sheets of 2026-11-30 (new look) and installs them under the OLD drawable names (no Kotlin change):
  G3 (G3-staff-and-small-v3-582335.jpg, 4x2): r_stick_wise_hit, r_stick_wise_raise, r_stick_wise_walk, r_stick_wise_walk_with_small,
     r_stick_small_hit, r_j_0, r_j_1
  G9 (G9-shop-accessories-frame1-582339.jpg, 4x3): r_cobra_acc_<bowtie cape detective fedora jester monocle pearls pirate propeller sunglasses viking vr>
The model printed a caption ("1 (cobra_acc_bowtie)") inside every cell: the bottom band of each cell is skipped, plus a few px of cell border.
Background = flat grey, removed with the grey method of make_cobra_cap_beads_2026_11_29.cut. Every picture keeps the canvas size of the picture
it replaces (the reader code lays them out relative to those sizes): trimmed, scaled to fit, bottom-centred (G3) / centred (G9).
Run from the repo root: python3 branding/tools/make_redraw_g3_g9_2026_11_30.py   (Pillow, numpy, scipy)"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_cobra_cap_beads_2026_11_29 import cut  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
G3 = ('G3-staff-and-small-v3-582335.jpg', 4, 2, 40,
      ['r_stick_wise_hit', 'r_stick_wise_raise', 'r_stick_wise_walk', 'r_stick_wise_walk_with_small', 'r_stick_small_hit', 'r_j_0', 'r_j_1'], True)
G9 = ('G9-shop-accessories-frame1-582339.jpg', 4, 3, 32,
      ['r_cobra_acc_' + n for n in 'bowtie cape detective fedora jester monocle pearls pirate propeller sunglasses viking vr'.split()], False)


def fit(pic, size, bottom):
    ys, xs = np.nonzero(np.asarray(pic)[..., 3] > 8)
    pic = pic.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    W, H = size
    k = min(W / pic.width, H / pic.height) * 0.97
    pic = pic.resize((max(1, round(pic.width * k)), max(1, round(pic.height * k))), Image.LANCZOS)
    canvas = Image.new('RGBA', size, (0, 0, 0, 0))
    canvas.alpha_composite(pic, ((W - pic.width) // 2, (H - pic.height) if bottom else (H - pic.height) // 2))
    return canvas


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    for f, cols, rows, band, names, bottom in (G3, G9):
        im = np.asarray(Image.open(D + f).convert('RGB'))
        h, w, _ = im.shape
        cw, ch = w / cols, h / rows
        for i, name in enumerate(names):
            r, c = divmod(i, cols)
            x0, x1 = round(c * cw) + 14, round((c + 1) * cw) - 14
            y0, y1 = round(r * ch) + 14, round((r + 1) * ch) - band
            rgba = cut(im[y0:y1, x0:x1])
            old = Image.open(OUT + name + '.webp')
            pic = fit(Image.fromarray(rgba, 'RGBA'), old.size, bottom)
            pic.save(CUTS + name + '.png')
            pic.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
            print(name, pic.size)
