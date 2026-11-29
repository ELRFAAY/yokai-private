"""Cuts the reaction stickers (owner sheets of 2026-11-29: S09 mocking laugh 5, S10 angry/thinking/cheering/chat 12) into
app/src/main/res/drawable-nodpi/r_re_<name>.webp (transparent, one common scale, 384 px square canvas).
Cells are hand boxes on the sheet (the English/Arabic captions and the grey dividers lie OUTSIDE the boxes). Same alpha method as
make_sheets_2026_11_24.to_rgba (outline core opaque, the rest un-blended from white so glows / confetti / steam keep their tint).
Run from the repo root: python3 branding/tools/make_reactions_2026_11_29.py   (Pillow, numpy, scipy)"""
import os
import sys

import numpy as np
from scipy import ndimage as ndi
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_sheets_2026_11_24 import to_rgba  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-29/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts-reactions/'

GAP = {'party': 26, 'angry': 20, 'huff': 14, 'cheer': 14}  # per-cell gap tolerance for confetti, steam puffs, motion lines
S09 = ('S09_mocking-laugh-kikiki-5.jpg', {
    'kiki': (70, 15, 470, 360), 'point': (520, 15, 900, 360), 'hysteric': (930, 15, 1330, 360),
    'smug': (220, 405, 590, 715), 'serious': (770, 405, 1110, 715)})
S10 = ('S10_angry-thinking-cheering-chat-12.jpg', {
    'angry': (30, 85, 295, 365), 'huff': (298, 110, 490, 365), 'shock': (492, 110, 685, 365),
    'think': (715, 115, 935, 365), 'idea': (935, 115, 1135, 365), 'scheme': (1140, 115, 1350, 365),
    'cheer': (35, 465, 265, 740), 'party': (268, 465, 490, 740), 'stars': (492, 465, 685, 745),
    'coffee': (715, 465, 925, 740), 'heart': (935, 465, 1135, 745), 'bye': (1140, 480, 1350, 745)})

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    cells = {}
    for f, boxes in (S09, S10):
        im = np.asarray(Image.open(D + f).convert('RGB')).astype(np.float32)
        for name, (x0, y0, x1, y1) in boxes.items():
            rgba, core = to_rgba(im[y0:y1, x0:x1])
            # drop stray specks (a neighbour's edge, a divider): keep only what is within GAP px (default 9) of the biggest piece
            m = rgba[..., 3] > 8
            lab, n = ndi.label(ndi.binary_dilation(m, iterations=GAP.get(name, 9)))
            if n > 1:
                biggest = np.argmax(ndi.sum(m, lab, range(1, n + 1))) + 1
                keep = m & (lab == biggest)
                rgba[..., 3] = np.where(keep, rgba[..., 3], 0)
            ys, xs = np.nonzero(rgba[..., 3] > 8)
            cells[name] = (f, Image.fromarray(rgba, 'RGBA').crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)))
    # one scale PER SHEET (S09 and S10 were drawn at different sizes): the biggest cell of each sheet fills 360 px
    big = {f: max(max(c.size) for g, c in cells.values() if g == f) for f in (S09[0], S10[0])}
    for name, (f, c) in cells.items():
        k = 360.0 / big[f]
        c = c.resize((max(1, round(c.width * k)), max(1, round(c.height * k))), Image.LANCZOS)
        canvas = Image.new('RGBA', (384, 384), (0, 0, 0, 0))
        canvas.alpha_composite(c, ((384 - c.width) // 2, 384 - 12 - c.height))  # sitting on the bottom edge
        canvas.save(CUTS + name + '.png')
        canvas.save(OUT + 'r_re_' + name + '.webp', 'WEBP', quality=90, method=6)
        print('r_re_' + name, c.size)
