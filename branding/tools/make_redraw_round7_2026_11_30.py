"""Round 7 of the new-look redraw: G14 (night-cap yawn, sheet 582450) -> r_sd_0..5.webp (330x372, same names, no Kotlin change).
Only the FIRST ROW of the sheet (6 stickers side by side, y < 268) is used; everything below it is leftovers of the reference image the generator echoed.
Stickers are found as connected components (their spacing is uneven), ordered left to right; one scale for all, bottom aligned (same ground line).
r_sd_6/7 are not used by the app and stay old. Run from repo root (Pillow, numpy, scipy)."""
import os

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

D = 'branding/mascot-models/new-sheets-2026-11-30/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
ROW_BOTTOM = 268

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'G14-nightcap-yawn-6-582450.jpg').convert('RGB'))[:ROW_BOTTOM]
    rgb = im.astype(np.float32)
    dark = rgb.min(axis=2) < 90
    core = ndi.binary_fill_holes(ndi.binary_closing(dark, iterations=3))
    opened = ndi.binary_opening(core, iterations=4)
    lab, n = ndi.label(opened)
    sizes = ndi.sum(opened, lab, range(1, n + 1))
    ids = [i + 1 for i, z in enumerate(sizes) if z > 3000]
    ids.sort(key=lambda i: ndi.center_of_mass(lab == i)[1])
    assert len(ids) == 6, (len(ids), sizes)
    cells = []
    for i in ids:
        body = ndi.binary_dilation(lab == i, iterations=7)
        a = ndi.gaussian_filter((core & body).astype(np.float32), 0.8)
        al = (np.clip(a * 1.3 - 0.15, 0, 1) * 255).astype(np.uint8)
        ys, xs = np.nonzero(al > 20)
        box = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
        pic = Image.fromarray(np.dstack([rgb.astype(np.uint8), al]), 'RGBA').crop(box)
        cells.append(pic)
    W, H = Image.open(OUT + 'r_sd_0.webp').size
    k = min(W / max(p.width for p in cells), H / max(p.height for p in cells)) * 0.97
    for n_, pic in enumerate(cells):
        pic = pic.resize((round(pic.width * k), round(pic.height * k)), Image.LANCZOS)
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(pic, ((W - pic.width) // 2, H - pic.height))
        name = 'r_sd_%d' % n_
        cv.save(CUTS + name + '.png')
        cv.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, pic.size)
