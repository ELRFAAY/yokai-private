"""Round 11: A1 (14 accessories alone, sheet 584592, 4x4 with grid lines, captions at the bottom of each cell) -> `r_acc_<name>.webp` (tight crop, natural size, transparent).
Names: viking detective monocle fedora cape propeller pearls pirate sunglasses jester vr bowtie cap beads. Placement (width relative to the dragon's hood, anchor) lives in `util/RAccessories.kt`.
Uses `cut_fx` of round 4. Run from repo root (Pillow, numpy, scipy)."""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_redraw_round4_2026_11_30 import cut_fx  # noqa: E402
from scipy import ndimage as ndi  # noqa: E402


def cut_loop(cell):
    """For open loops (beads, pearls): no hole filling, the inside of the loop must stay transparent."""
    rgb = cell.astype(np.float32)
    border = np.concatenate([rgb[:6].reshape(-1, 3), rgb[-6:].reshape(-1, 3), rgb[:, :6].reshape(-1, 3), rgb[:, -6:].reshape(-1, 3)])
    d = np.abs(rgb - np.median(border, axis=0)).max(axis=2)
    solid = ndi.binary_opening(d > 28, iterations=2)  # drops the thin grid line of the sheet
    lab, n = ndi.label(ndi.binary_dilation(solid, iterations=2))
    sizes = ndi.sum(solid, lab, range(1, n + 1))
    keep = np.isin(lab, [i + 1 for i, z in enumerate(sizes) if z > sizes.max() * 0.05])
    alpha = np.clip((d - 14) / 22.0, 0, 1) * keep
    return np.dstack([rgb, alpha * 255]).astype(np.uint8)

D = 'branding/mascot-models/new-sheets-2026-12-01/'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = D + 'cuts/'
NAMES = 'viking detective monocle fedora cape propeller pearls pirate sunglasses jester vr bowtie cap beads'.split()

if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(D + 'A1-accessories-14-584592.jpg').convert('RGB'))
    h, w, _ = im.shape
    cw, ch = w / 4, h / 4
    for i, name in enumerate(NAMES):
        r, c = divmod(i, 4)
        x0, x1 = round(c * cw) + 9, round((c + 1) * cw) - 9
        y0, y1 = round(r * ch) + 9, round((r + 1) * ch) - 38
        a = (cut_loop if name in ('beads', 'pearls') else cut_fx)(im[y0:y1, x0:x1])
        ys, xs = np.nonzero(a[..., 3] > 20)
        pic = Image.fromarray(a, 'RGBA').crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
        pic.save(CUTS + 'r_acc_%s.png' % name)
        pic.save(OUT + 'r_acc_%s.webp' % name, 'WEBP', quality=92, method=6)
        print(name, pic.size)
