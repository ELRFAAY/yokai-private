"""Round 4 of the new-look redraw: G11 (spare 9 reaction stickers, sheet 582360, 3x3) -> r_re_{huff,hysteric,idea,point,scheme,serious,shock,smug,stars}.webp.
Same drawable names/sizes (384x384), no Kotlin change. Captions under the cells are skipped. Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_cobra_cap_beads_2026_11_29 import cut  # noqa: E402
from scipy import ndimage as ndi  # noqa: E402


def cut_fx(cell):
    """Like cut() but keeps the small detached effects (bulb, stars, shock lines, steam): anything clearly different from the grey within 60 px of the body."""
    rgb = cell.astype(np.float32)
    border = np.concatenate([rgb[:6].reshape(-1, 3), rgb[-6:].reshape(-1, 3), rgb[:, :6].reshape(-1, 3), rgb[:, -6:].reshape(-1, 3)])
    bg = np.median(border, axis=0)
    d = np.abs(rgb - bg).max(axis=2)
    dark = rgb.min(axis=2) < 90
    core = ndi.binary_fill_holes(ndi.binary_closing(dark, iterations=3))
    lab, n = ndi.label(core)
    sizes = ndi.sum(core, lab, range(1, n + 1))
    body = lab == (1 + int(np.argmax(sizes)))
    solid = ndi.binary_opening(d > 28, iterations=1)
    near = ndi.binary_dilation(body, iterations=60)
    lab2, n2 = ndi.label(solid | core)
    ids = [i for i in range(1, n2 + 1) if (lab2 == i).sum() > 60 and (near & (lab2 == i)).any()]
    keep = np.isin(lab2, ids)
    alpha = np.where(core, 1.0, np.clip((d - 14) / 22.0, 0, 1)) * keep
    return np.dstack([rgb, alpha * 255]).astype(np.uint8)

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
NAMES = ['r_re_' + n for n in 'huff hysteric idea point scheme serious shock smug stars'.split()]

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G11-reaction-stickers-spare-9-582360.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 3, h / 3
    cells = []
    for i in range(9):
        r, c = divmod(i, 3)
        x0, x1 = round(c * cw) + 6, round((c + 1) * cw) - 6
        y0, y1 = round(r * ch) + (2 if r == 0 else 26), round((r + 1) * ch) - 34
        cells.append(cut_fx(im[y0:y1, x0:x1]))
    box = None
    for a in cells:
        ys, xs = np.nonzero(a[..., 3] > 8)
        b = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
        box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    for name, a in zip(NAMES, cells):
        W, H = Image.open(OUT + name + '.webp').size
        pic = Image.fromarray(a, 'RGBA').crop(box)
        k = min(W / pic.width, H / pic.height) * 0.97
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        cv.save(CUTS + name + '.png')
        cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, cv.size)
