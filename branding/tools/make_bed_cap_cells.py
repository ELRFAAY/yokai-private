"""Cuts the 6 BED frames (night cap, striped quilt) of the little dragon from the owner's sheet of 2026-11-29 into r_bedcap_0..5.
NOTE: the file is named S07_tea-8-frames.jpg but it holds the 6 bed scenes (the names S06/S07 are swapped, see NEWEST-126).
Grid 3 x 2, background = white connected to the edge only, no halo; frames share ONE scale (widest frame = 480 px, like r_bed_*), the floor
of the bed on the bottom of one common canvas, centred. Run from the repo root (Pillow, numpy, scipy).
"""
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

SRC = 'branding/mascot-models/new-sheets-2026-11-29/S07_tea-8-frames.jpg'
RES = 'app/src/main/res/drawable-nodpi/'

im = np.array(Image.open(SRC).convert('RGB')).astype(np.int16)
H, W, _ = im.shape
white = (im > 235).all(axis=2)
lab, _ = ndi.label(white)
border = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
fg = ~np.isin(lab, list(border))
plab, n = ndi.label(fg)
yy, xx = np.mgrid[0:H, 0:W]
cellid = np.minimum((yy / (H / 2)).astype(int), 1) * 3 + np.minimum((xx / (W / 3)).astype(int), 2)
m = fg & (plab > 0)
cnt = np.bincount(plab[m].astype(np.int64) * 6 + cellid[m], minlength=(n + 1) * 6).reshape(n + 1, 6)
best = cnt.argmax(axis=1)
share = np.sort(cnt, axis=1)[:, -2] / np.maximum(cnt.sum(axis=1), 1)
owner = np.where(m, best[plab], -1)
split = np.isin(plab, np.nonzero(share >= 0.2)[0]) & fg
owner[split] = cellid[split]
sizes = ndi.sum(fg, plab, range(1, n + 1))
tiny = np.isin(plab, [i + 1 for i, s in enumerate(sizes) if s < 40])
owner[tiny] = -1

frames = []
for k in range(6):
    mk = owner == k
    ys, xs = np.nonzero(mk)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    a = ndi.gaussian_filter(mk.astype(np.float32), 0.7)
    a = np.where(mk, 1.0, np.clip(a * 1.6, 0, 1) * ndi.binary_dilation(mk, iterations=1))
    a = np.where(~mk & (im.min(axis=2) > 200), 0.0, a)
    frames.append(Image.fromarray(np.dstack([im.astype(np.uint8), (a * 255).astype(np.uint8)])[y0:y1, x0:x1], 'RGBA'))
s = 480.0 / max(f.width for f in frames)
frames = [f.resize((max(1, round(f.width * s)), max(1, round(f.height * s))), Image.LANCZOS) for f in frames]
CW, CH = max(f.width for f in frames), max(f.height for f in frames)
for k, f in enumerate(frames):
    cv = Image.new('RGBA', (CW, CH), (0, 0, 0, 0))
    cv.alpha_composite(f, ((CW - f.width) // 2, CH - f.height))
    cv.save(RES + 'r_bedcap_%d.webp' % k, 'WEBP', quality=88, method=6)
print('canvas', CW, CH, 'scale %.3f' % s)
