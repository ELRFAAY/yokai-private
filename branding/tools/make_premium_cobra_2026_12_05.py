"""Cuts the owner's sheet of 12 PREMIUM cobra accessories (new-sheets-2026-12-05/premium-cobra-12-587288.jpg, a 4x3 grid on plain white, each cell = the
cobra wearing one item) into app/src/main/res/drawable-nodpi/r_cobra_acc_<name>.webp (same kind of picture as the other r_cobra_acc_*, height 340 px).
All 12 cells are cropped to the SAME box so the cobra keeps its place. Order (row by row): crown, dragonhorn, wizard, kabuto, halo, wings, royalcape,
gmonocle, necklace, shoulders, goldglasses, pharaoh. Run from the repo root: python3 branding/tools/make_premium_cobra_2026_12_05.py (Pillow, numpy, scipy)"""
import os

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

SRC = 'branding/mascot-models/new-sheets-2026-12-05/premium-cobra-12-587288.jpg'
OUT = 'app/src/main/res/drawable-nodpi/'
NAMES = ['crown', 'dragonhorn', 'wizard', 'kabuto', 'halo', 'wings', 'royalcape', 'gmonocle', 'necklace', 'shoulders', 'goldglasses', 'pharaoh']


def cut(cell):
    rgb = cell.astype(np.float32)
    d = 255.0 - rgb.min(axis=2)               # distance from white
    solid = ndi.binary_opening(d > 22, iterations=1)
    solid = ndi.binary_fill_holes(ndi.binary_closing(solid, iterations=2))
    solid &= rgb.min(axis=2) < 238             # white pockets enclosed by the tail / wings are background, not part of the picture
    lab, n = ndi.label(solid)
    if n > 1:
        sizes = ndi.sum(solid, lab, range(1, n + 1))
        solid = np.isin(lab, [i + 1 for i, s in enumerate(sizes) if s >= 40])   # drop specks, keep small parts (halo ring, monocle chain)
    alpha = np.where(solid, 1.0, np.clip((d - 10) / 30.0, 0, 1) * ndi.binary_dilation(solid, iterations=3))
    return np.dstack([rgb, alpha * 255]).astype(np.uint8)


if __name__ == '__main__':
    im = np.asarray(Image.open(SRC).convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w // 4, h // 3
    cells = [cut(im[r * ch:(r + 1) * ch, c * cw:(c + 1) * cw]) for r in range(3) for c in range(4)]
    ys = np.concatenate([np.nonzero(a[..., 3] > 8)[0] for a in cells])
    xs = np.concatenate([np.nonzero(a[..., 3] > 8)[1] for a in cells])
    box = (max(xs.min() - 6, 0), max(ys.min() - 6, 0), min(xs.max() + 7, cw), min(ys.max() + 7, ch))
    k = 340.0 / (box[3] - box[1])
    for name, a in zip(NAMES, cells):
        pic = Image.fromarray(a, 'RGBA').crop(box)
        pic = pic.resize((round(pic.width * k), 340), Image.LANCZOS)
        pic.save(OUT + 'r_cobra_acc_' + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, pic.size)
