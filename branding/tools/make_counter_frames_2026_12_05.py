"""Cuts the owner's 4 reader-counter pill frames (new-sheets-2026-12-05/counter-pill-frames-4-587290.jpg, 4 rows on plain white) into
app/src/main/res/drawable-nodpi/r_ctrf_<gold|violet|ruby|blue>.webp, each cropped tight to its own frame (transparent outside the frame; the dark green
inside stays solid). The counter stretches the picture to the size of the XP pill. Run from the repo root (Pillow, numpy, scipy)."""
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

SRC = 'branding/mascot-models/new-sheets-2026-12-05/counter-pill-frames-4-587290.jpg'
OUT = 'app/src/main/res/drawable-nodpi/'
NAMES = ['gold', 'violet', 'ruby', 'blue']

im = np.asarray(Image.open(SRC).convert('RGB')).astype(np.float32)
h, w, _ = im.shape
for i, name in enumerate(NAMES):
    cell = im[i * h // 4:(i + 1) * h // 4]
    d = 255.0 - cell.min(axis=2)
    solid = ndi.binary_opening(d > 22, iterations=1)
    solid = ndi.binary_fill_holes(ndi.binary_closing(solid, iterations=2)) & (cell.min(axis=2) < 238)
    lab, n = ndi.label(solid)
    if n > 1:
        sizes = ndi.sum(solid, lab, range(1, n + 1))
        solid = np.isin(lab, [k + 1 for k, s in enumerate(sizes) if s >= 40])
    alpha = np.where(solid, 1.0, np.clip((d - 10) / 30.0, 0, 1) * ndi.binary_dilation(solid, iterations=3))
    pic = Image.fromarray(np.dstack([cell, alpha * 255]).astype(np.uint8), 'RGBA')
    ys, xs = np.nonzero(alpha > 0.03)
    pic = pic.crop((max(xs.min() - 3, 0), max(ys.min() - 3, 0), xs.max() + 4, ys.max() + 4))
    pic = pic.resize((800, round(pic.height * 800 / pic.width)), Image.LANCZOS)
    pic.save(OUT + 'r_ctrf_' + name + '.webp', 'WEBP', quality=90, method=6)
    print(name, pic.size)
