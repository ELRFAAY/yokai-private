"""Cuts the owner's Friday-outfit motion sheet (new-sheets-2026-11-29/friday/FRIDAY-FRAMES-581005.jpg, 4 cols x 3 rows, no prayer beads) into
app/src/main/res/drawable-nodpi/r_fri_1..12.webp. Rows: 1-4 idle breathing, 5-8 wave hello (open mouth), 9-12 blessing / bow.
Every frame keeps its place in its cell (the sheet was drawn on one baseline at one size), then all 12 are cropped to the SAME union box, so
the loop does not jump. Alpha method = make_sheets_2026_11_24.to_rgba (outline core opaque, the rest un-blended from white).
Run from the repo root: python3 branding/tools/make_friday_frames_2026_11_29.py"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_sheets_2026_11_24 import to_rgba  # noqa: E402

SRC = 'branding/mascot-models/new-sheets-2026-11-29/friday/FRIDAY-FRAMES-581005.jpg'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = 'branding/mascot-models/new-sheets-2026-11-29/friday/cuts/'

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(SRC).convert('RGB')).astype(np.float32)
    h, w, _ = im.shape
    cw, ch = w / 4, h / 3
    frames = []
    for i in range(12):
        r, c = divmod(i, 4)
        x0, x1, y0, y1 = round(c * cw) + 3, round((c + 1) * cw) - 3, round(r * ch) + 3, round((r + 1) * ch) - 3
        rgba, core = to_rgba(im[y0:y1, x0:x1])
        frames.append(rgba)
    # union box over all frames, then every frame is cropped to it (same size, same baseline)
    ys = np.concatenate([np.nonzero(f[..., 3] > 8)[0] for f in frames])
    xs = np.concatenate([np.nonzero(f[..., 3] > 8)[1] for f in frames])
    box = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
    bw, bh = box[2] - box[0], box[3] - box[1]
    k = 512.0 / max(bw, bh)
    for i, f in enumerate(frames, 1):
        a = Image.fromarray(f, 'RGBA').crop(box).resize((round(bw * k), round(bh * k)), Image.LANCZOS)
        a.save(CUTS + 'r_fri_%d.png' % i)
        a.save(OUT + 'r_fri_%d.webp' % i, 'WEBP', quality=90, method=6)
    print('frames', a.size)
