"""Round 6 of the new-look redraw: G13 (6 home-bed scenes, sheet 582406, 3x2, captions at the top-left of each cell) -> r_bedcap_0..5.webp.
Same bed/camera in all frames, so ONE union window and ONE scale for the sheet (the bed stays put between frames). Same names/size, no Kotlin change.
Run from repo root (Pillow, numpy, scipy)."""
import os

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'


def cut_bed(cell):
    rgb = cell.astype(np.float32)
    dark = rgb.min(axis=2) < 90
    core = ndi.binary_fill_holes(ndi.binary_closing(dark, iterations=3))
    opened = ndi.binary_opening(core, iterations=4)  # drops caption letters and thin lines
    lab, n = ndi.label(opened)
    sizes = ndi.sum(opened, lab, range(1, n + 1))
    body = np.isin(lab, [i + 1 for i, z in enumerate(sizes) if z > sizes.max() * 0.01])  # bed + cobra + the small z / bubble parts
    keep = core & ndi.binary_dilation(body, iterations=7)
    # the small detached effects (z letters, bubble) are thin: add every dark component > 40 px that lies within 90 px of the body (captions are outside the window)
    lab2, n2 = ndi.label(core)
    near = ndi.binary_dilation(body, iterations=90)
    for i in range(1, n2 + 1):
        m = lab2 == i
        if m.sum() > 40 and (m & near).any():
            keep |= m
    a = ndi.gaussian_filter(keep.astype(np.float32), 0.8)
    return np.dstack([rgb, np.clip(a * 1.3 - 0.15, 0, 1) * 255]).astype(np.uint8)


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G13-home-bed-6-582406.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 3, h / 2
    cells = []
    for i in range(6):
        r, c = divmod(i, 3)
        x0, x1 = round(c * cw) + 4, round((c + 1) * cw) - 4
        y0, y1 = round(r * ch) + 30, round((r + 1) * ch)
        cells.append(cut_bed(im[y0:y1, x0:x1]))
    box = None
    for a in cells:
        ys, xs = np.nonzero(a[..., 3] > 20)
        b = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
        box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    W, H = Image.open(OUT + 'r_bedcap_0.webp').size
    k = min(W / (box[2] - box[0]), H / (box[3] - box[1])) * 0.97
    for i, a in enumerate(cells):
        pic = Image.fromarray(a, 'RGBA').crop(box)
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        name = 'r_bedcap_%d' % i
        cv.save(CUTS + name + '.png')
        cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, pic.size)
