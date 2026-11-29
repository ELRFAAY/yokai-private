"""Cuts the between-chapters sleep frames of the little dragon from the owner's sheets of 2026-11-29 (branding/mascot-models/new-sheets-2026-11-29/):
S04 blanket (5 frames: drag it, cover the tail, pull it up, snuggle under, ready to sleep) and S02 sleep poses (5 frames; the 5th = snug under a blanket).
The English/Arabic labels under the frames are removed: small neutral (grey/black) pieces are text, the dragon's outline is dark GREEN.
Same scale for all frames (hood width of the S02 'sitting nap' = the standard dragon's hood), floor aligned, centred, one common canvas.
Output: app/src/main/res/drawable-nodpi/r_cs_b0..b4 (blanket), r_cs_s0..s4 (sleep poses). Run from the repo root (Pillow, numpy, scipy).
"""
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

D = 'branding/mascot-models/new-sheets-2026-11-29/'
RES = 'app/src/main/res/drawable-nodpi/'
STD = RES + 'r_mascot_happy.webp'


def pieces(path):
    im = np.array(Image.open(path).convert('RGB')).astype(np.int16)
    H, W, _ = im.shape
    white = (im > 225).all(axis=2)
    lab, _ = ndi.label(white)
    border = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    fg = ~np.isin(lab, list(border))
    plab, n = ndi.label(fg)
    sizes = ndi.sum(fg, plab, range(1, n + 1))
    gr = ndi.mean(im[..., 1] - im[..., 0], plab, range(1, n + 1))  # text is neutral: green minus red close to 0
    keep = np.zeros(n + 1, bool)
    for i in range(1, n + 1):
        text = sizes[i - 1] < 7000 and gr[i - 1] < 9
        keep[i] = (sizes[i - 1] > 40) and not text
    return im.astype(np.uint8), plab, keep, H, W


def cells(path, split_y):
    """5 frames: 3 on the top row, 2 centred on the bottom row."""
    im, plab, keep, H, W = pieces(path)
    owner = np.full((H, W), -1, np.int16)
    for i in range(1, keep.size):
        if not keep[i]:
            continue
        m = plab == i
        ys, xs = np.nonzero(m)
        cy, cx = ys.mean(), xs.mean()
        owner[m] = int(cx / (W / 3)) if cy < split_y * H else 3 + int(cx / (W / 2))
    out = []
    for k in range(5):
        m = owner == k
        ys, xs = np.nonzero(m)
        y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
        a = ndi.gaussian_filter(m.astype(np.float32), 0.7)
        a = np.where(m, 1.0, np.clip(a * 1.6, 0, 1) * ndi.binary_dilation(m, iterations=1))
        a = np.where(~m & (im.min(axis=2) > 190), 0.0, a)
        out.append(Image.fromarray(np.dstack([im, (a * 255).astype(np.uint8)])[y0:y1, x0:x1], 'RGBA'))
    return out


def hood_width(im):
    a = np.array(im)[..., 3] > 10
    ys, xs = np.nonzero(a)
    top, h = ys.min(), ys.max() - ys.min()
    best = 0
    for y in range(top + int(h * 0.30), top + int(h * 0.55)):
        row = np.nonzero(a[y])[0]
        if len(row):
            best = max(best, row.max() - row.min())
    return best


if __name__ == '__main__':
    blanket = cells(D + 'S04_blanket-drag-pull-5-ar-labels.jpg', 0.36)
    sleep = cells(D + 'S02_sleep-poses-no-bed-5.jpg', 0.50)
    std = hood_width(Image.open(STD).convert('RGBA'))
    s = std / float(hood_width(sleep[3]))  # S02 'sitting nap'
    print('scale', round(s, 3))
    frames = [('r_cs_b%d' % i, f) for i, f in enumerate(blanket)] + [('r_cs_s%d' % i, f) for i, f in enumerate(sleep)]
    sc = [(n, f.resize((max(1, round(f.width * s)), max(1, round(f.height * s))), Image.LANCZOS)) for n, f in frames]
    W = max(f.width for _, f in sc)
    H = max(f.height for _, f in sc)
    for n, f in sc:
        cv = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        cv.alpha_composite(f, ((W - f.width) // 2, H - f.height))
        cv.save(RES + n + '.webp', 'WEBP', quality=88, method=6)
    print('canvas', W, H)
