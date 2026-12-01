"""Round 10 (1 Dec): sheets of branding/mascot-models/new-sheets-2026-12-01/
 T1 tea glass (584209, 3x2, no captions)  -> r_se_g0..g5.webp (383x389 like r_se_3; full glass -> empty glass; one union window + one scale so he does not move)
 H1 hang (584211, 4x2, white sticker border, fist up) -> r_hang_0..7.webp (330x372, bottom aligned, white halo removed)
Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

sys.path.insert(0, os.path.dirname(__file__))
from make_redraw_round4_2026_11_30 import cut_fx  # noqa: E402

D = 'branding/mascot-models/new-sheets-2026-12-01/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'


def cut_core(cell):
    """white-border stickers: keep only what is inside the dark outline (like round 5)"""
    rgb = cell.astype(np.float32)
    core = ndi.binary_fill_holes(ndi.binary_closing(rgb.min(axis=2) < 90, iterations=3))
    opened = ndi.binary_opening(core, iterations=4)
    lab, n = ndi.label(opened)
    sizes = ndi.sum(opened, lab, range(1, n + 1))
    body = np.isin(lab, [i + 1 for i, z in enumerate(sizes) if z > sizes.max() * 0.04])
    keep = core & ndi.binary_dilation(body, iterations=7)
    a = ndi.gaussian_filter(keep.astype(np.float32), 0.8)
    return np.dstack([rgb, np.clip(a * 1.3 - 0.15, 0, 1) * 255]).astype(np.uint8)


def grid(path, cols, rows, fn, top=4, bottom=4):
    im = np.asarray(Image.open(path).convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / cols, h / rows
    out = []
    for i in range(cols * rows):
        r, c = divmod(i, cols)
        out.append(fn(im[round(r * ch) + top:round((r + 1) * ch) - bottom, round(c * cw) + 4:round((c + 1) * cw) - 4]))
    return out


def box_of(a):
    ys, xs = np.nonzero(a[..., 3] > 20)
    return xs.min(), ys.min(), xs.max() + 1, ys.max() + 1


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    # --- tea glass: union box, centre/bottom like the old frames
    cells = grid(D + 'T1-tea-glass-6-584209.jpg', 3, 2, cut_fx)
    bs = [box_of(a) for a in cells]
    box = (min(b[0] for b in bs), min(b[1] for b in bs), max(b[2] for b in bs), max(b[3] for b in bs))
    W, H = Image.open(OUT + 'r_se_3.webp').size
    k = min(W / (box[2] - box[0]), H / (box[3] - box[1])) * 0.97
    for i, a in enumerate(cells):
        pic = Image.fromarray(a, 'RGBA').crop(box)
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        cv.save(CUTS + 'r_se_g%d.png' % i)
        cv.save(OUT + 'r_se_g%d.webp' % i, 'WEBP', quality=90, method=6)
    # --- hang: each frame bottom aligned on the union of all (the hand is at the top)
    cells = grid(D + 'H1-hang-8-584211.jpg', 4, 2, cut_core)
    bs = [box_of(a) for a in cells]
    pics = [Image.fromarray(a, 'RGBA').crop(b) for a, b in zip(cells, bs)]
    W, H = 330, 372
    k = min(W / max(p.width for p in pics), H / max(p.height for p in pics)) * 0.97
    for i, pic in enumerate(pics):
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, 0))  # hangs from the TOP edge: top aligned
        cv.save(CUTS + 'r_hang_%d.png' % i)
        cv.save(OUT + 'r_hang_%d.webp' % i, 'WEBP', quality=90, method=6)
    print('ok')
