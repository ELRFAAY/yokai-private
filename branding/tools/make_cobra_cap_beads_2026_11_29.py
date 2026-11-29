"""Cuts the owner's two new cobra shop pictures (new-sheets-2026-11-29/beads/CAP-AND-BEADS-ACC-581010.jpg: left = white prayer cap, right = prayer
beads) into app/src/main/res/drawable-nodpi/r_cobra_acc_cap.webp / r_cobra_acc_beads.webp (same kind of picture as the other r_cobra_acc_*).
The sheet has a flat GREY background (not white): the background colour is measured on the border, the outline core (dark outline closed + holes
filled) stays opaque, everything else gets alpha from its distance to the background colour (so the light-grey-outlined white cap stays, the
background goes). Both cells are cropped to the SAME box (the cobra keeps its place), height 340 px like the other accessory pictures.
Run from the repo root: python3 branding/tools/make_cobra_cap_beads_2026_11_29.py   (Pillow, numpy, scipy)"""
import os

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

SRC = 'branding/mascot-models/new-sheets-2026-11-29/beads/CAP-AND-BEADS-ACC-581010.jpg'
OUT = 'app/src/main/res/drawable-nodpi/'
CUTS = 'branding/mascot-models/new-sheets-2026-11-29/beads/cuts/'


def cut(cell):
    rgb = cell.astype(np.float32)
    border = np.concatenate([rgb[:6].reshape(-1, 3), rgb[-6:].reshape(-1, 3), rgb[:, :6].reshape(-1, 3), rgb[:, -6:].reshape(-1, 3)])
    bg = np.median(border, axis=0)
    d = np.abs(rgb - bg).max(axis=2)
    dark = rgb.min(axis=2) < 90
    core = ndi.binary_fill_holes(ndi.binary_closing(dark, iterations=3))
    lab, n = ndi.label(core)
    if n > 1:
        sizes = ndi.sum(core, lab, range(1, n + 1))
        core = np.isin(lab, [i + 1 for i, s in enumerate(sizes) if s >= 0.002 * core.size])
    # everything clearly different from the grey and touching the core (the white cap, the beads' light parts) is solid too
    solid = d > 28
    solid = ndi.binary_opening(solid, iterations=1)
    near = ndi.binary_dilation(core, iterations=6)
    lab2, n2 = ndi.label(solid | core)
    keep = np.isin(lab2, np.unique(lab2[near & (lab2 > 0)]))
    mask = keep & (core | solid)
    alpha = np.where(core, 1.0, np.clip((d - 14) / 22.0, 0, 1)) * keep
    alpha = np.where(mask, np.maximum(alpha, np.where(core, 1.0, 0.0)), alpha)
    return np.dstack([rgb, alpha * 255]).astype(np.uint8)


if __name__ == '__main__':
    os.makedirs(CUTS, exist_ok=True)
    im = np.asarray(Image.open(SRC).convert('RGB'))
    h, w, _ = im.shape
    mid = w // 2
    cells = {'r_cobra_acc_cap': im[:, 6:mid - 8], 'r_cobra_acc_beads': im[:, mid + 8:w - 6]}
    out = {k: cut(v) for k, v in cells.items()}
    ys = np.concatenate([np.nonzero(a[..., 3] > 8)[0] for a in out.values()])
    xs = np.concatenate([np.nonzero(a[..., 3] > 8)[1] for a in out.values()])
    box = (max(xs.min() - 6, 0), max(ys.min() - 6, 0), xs.max() + 7, ys.max() + 7)
    k = 340.0 / (box[3] - box[1])
    for name, a in out.items():
        pic = Image.fromarray(a, 'RGBA').crop(box)
        pic = pic.resize((round(pic.width * k), 340), Image.LANCZOS)
        pic.save(CUTS + name + '.png')
        pic.save(OUT + name + '.webp', 'WEBP', quality=90, method=6)
        print(name, pic.size)
