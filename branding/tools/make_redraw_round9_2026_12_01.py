"""Round 9: G16 (backpack turntable, sheet 583820, 4x2) -> `r_bp_0..6.webp` (330x372, ONE scale, bottom aligned like r_sd_*) + `r_bp_icon.webp` (256x256, centred).
bp_0 front, bp_1 3/4, bp_2 side, bp_3 3/4 back, bp_4 back, bp_5 back with the flap open (glow), bp_6 looks over the shoulder, icon = the backpack alone.
Uses `cut_fx` of round 4 (keeps the detached sparkles). Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_redraw_round4_2026_11_30 import cut_fx  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G16-backpack-turntable-8-583820.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 4, h / 2
    pics = []
    for i in range(8):
        r, c = divmod(i, 4)
        x0, x1 = round(c * cw) + 6, round((c + 1) * cw) - 6
        y0, y1 = round(r * ch) + (4 if r == 0 else 30), round((r + 1) * ch) - 44
        a = cut_fx(im[y0:y1, x0:x1])
        ys, xs = np.nonzero(a[..., 3] > 20)
        pics.append(Image.fromarray(a, 'RGBA').crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)))
    W, H = 330, 372
    k = min(W / max(p.width for p in pics[:7]), H / max(p.height for p in pics[:7])) * 0.97
    for i, pic in enumerate(pics[:7]):
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        cv.save(CUTS + 'r_bp_%d.png' % i)
        cv.save(OUT + 'r_bp_%d.webp' % i, 'WEBP', quality=90, method=6)
        print('r_bp_%d' % i, pic.size)
    ic = pics[7]
    k = 256 * 0.96 / max(ic.width, ic.height)
    ic = ic.resize((round(ic.width * k), round(ic.height * k)), Image.LANCZOS)
    cv = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    cv.alpha_composite(ic, ((256 - ic.width) // 2, (256 - ic.height) // 2))
    cv.save(CUTS + 'r_bp_icon.png')
    cv.save(OUT + 'r_bp_icon.webp', 'WEBP', quality=90, method=6)
