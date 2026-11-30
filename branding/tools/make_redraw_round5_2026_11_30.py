"""Round 5 of the new-look redraw: G12 (9 sleep stickers, sheet 582376, 3x3, white sticker outline) ->
r_cs_b0..b4 (blanket sequence: grab, pull, cover, yawn under it, curl up) = sleep_1..5 and r_cs_s4 (snug asleep under the blanket) = sleep_9.
sleep_6 (coiled, bubble), sleep_7 (pillow) and sleep_8 (flat) are cut to `cuts/r_sl_6..8.png` only (spare idle/sleep poses, not installed).
The white sticker halo is removed (only the area inside the dark outline stays). Same drawable names/size (442x329), no Kotlin change.
Run from repo root (Pillow, numpy, scipy)."""
import os

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage as ndi

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
NAMES = ['r_cs_b0', 'r_cs_b1', 'r_cs_b2', 'r_cs_b3', 'r_cs_b4', 'r_sl_6', 'r_sl_7', 'r_sl_8', 'r_cs_s4']  # index = sleep_N - 1


def cut_sticker(cell):
    rgb = cell.astype(np.float32)
    mn = rgb.min(axis=2)
    dark = mn < 90
    core = ndi.binary_fill_holes(ndi.binary_closing(dark, iterations=3))
    opened = ndi.binary_opening(core, iterations=4)  # kills the thin grey halo edge lines and the caption letters
    lab, n = ndi.label(opened)
    sizes = ndi.sum(opened, lab, range(1, n + 1))
    body = np.isin(lab, [i + 1 for i, z in enumerate(sizes) if z > sizes.max() * 0.04])  # the pose may be split in 2 parts (blanket + body); captions are far smaller
    keep = core & ndi.binary_dilation(body, iterations=7)
    a = ndi.gaussian_filter(keep.astype(np.float32), 0.8)
    return np.dstack([rgb, np.clip(a * 1.3 - 0.15, 0, 1) * 255]).astype(np.uint8)


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G12-sleep-stickers-9-582376.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 3, h / 3
    cells = []
    for i in range(9):
        r, c = divmod(i, 3)
        x0, x1 = round(c * cw) + 4, round((c + 1) * cw) - 4
        y0, y1 = round(r * ch) + (2 if r == 0 else 28), round((r + 1) * ch) - 36
        cells.append(cut_sticker(im[y0:y1, x0:x1]))
    # one scale for the whole sheet so the size stays stable between frames; each pose is bottom-centred on its own box
    boxes = []
    for a in cells:
        ys, xs = np.nonzero(a[..., 3] > 20)
        boxes.append((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    maxw = max(b[2] - b[0] for b in boxes)
    maxh = max(b[3] - b[1] for b in boxes)
    W, H = Image.open(OUT + 'r_cs_b0.webp').size
    k = min(W / maxw, H / maxh) * 0.97
    for i, (a, b) in enumerate(zip(cells, boxes)):
        pic = Image.fromarray(a, 'RGBA').crop(b)
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        name = NAMES[i]
        cv.save(CUTS + name + '.png')
        if name.startswith('r_cs_'):
            cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(i + 1, name, pic.size)
