"""Round 3 of the new-look redraw: G6 (tea sticker) -> r_se_3..7, G8 (cobra power stages) -> r_cobra_pow_0..4, G9 v2 (shop accessories frame 1) -> r_cobra_acc_*.
Same drawable names/sizes (no Kotlin change). One union window + one scale per sheet. Captions under the cells are skipped; for G9 v2 the caption
of a row sits inside the next row's window, so small components (text) are dropped. Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

sys.path.insert(0, os.path.dirname(__file__))
from make_cobra_cap_beads_2026_11_29 import cut  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
ACC = ['r_cobra_acc_' + n for n in 'bowtie cape detective fedora jester monocle pearls pirate propeller sunglasses viking vr'.split()]
# file, names, cols, rows, top, bottom-band, drop-small-components
SHEETS = [('G6-sticker-tea-5-582348.jpg', ['r_se_%d' % i for i in range(3, 8)], 4, 2, 14, 34, False),
          ('G8-cobra-power-5-582349.jpg', ['r_cobra_pow_%d' % i for i in range(5)], 4, 2, 14, 34, False),
          ('G9-shop-accessories-frame1-v2-582350.jpg', ACC, 4, 3, 8, 6, True)]


def clean(a):
    lab, n = ndimage.label(a[..., 3] > 8)
    if n > 1:
        sizes = ndimage.sum(np.ones_like(lab), lab, range(1, n + 1))
        keep = np.isin(lab, [i + 1 for i, s in enumerate(sizes) if s > sizes.max() * 0.2])
        a = a.copy()
        a[~keep] = 0
        for sl in ndimage.find_objects(ndimage.label(a[..., 3] > 8)[0]):  # caption line: wide and thin
            if sl[0].stop - sl[0].start < 22 and sl[1].stop - sl[1].start > 90:
                a[sl] = 0
    return a


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    for f, names, cols, rows, top, band, small in SHEETS:
        im = np.asarray(Image.open(D + f).convert('RGB'))
        h, w, _ = im.shape
        cw, ch = w / cols, h / rows
        cells = []
        for i in range(len(names)):
            r, c = divmod(i, cols)
            x0, x1 = round(c * cw) + 10, round((c + 1) * cw) - 10
            y0, y1 = round(r * ch) + top, round((r + 1) * ch) - band
            if small:  # captions sit 3-18 px below the row boundary of the previous row: window ends before the own caption
                y1 = round(r * ch) + 250
            a = cut(im[y0:y1, x0:x1])
            cells.append(clean(a) if small else a)
        box = None
        for a in cells:
            ys, xs = np.nonzero(a[..., 3] > 8)
            b = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
            box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
        for name, a in zip(names, cells):
            W, H = Image.open(OUT + name + '.webp').size
            pic = Image.fromarray(a, 'RGBA').crop(box)
            k = min(W / pic.width, H / pic.height) * 0.97
            pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
            cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
            cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
            cv.save(CUTS + name + '.png')
            cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
            print(name, cv.size)
