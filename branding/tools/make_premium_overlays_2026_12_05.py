"""Cuts the 12 premium accessories ALONE (new-sheets-2026-12-05/premium-items-only-12-587289.jpg, 4x3 grid on white, every item at the same place as on the
cobra sheet 587288) into app/src/main/res/drawable-nodpi/r_acc_g_<name>.webp (the overlays `RAccessories` draws on the little dragon) and prints the Spec
numbers (width in hood widths, y, dx) measured against the cobra of the necklace cell, with the SAME hood rule RAccessories uses.
Run from the repo root (Pillow, numpy, scipy)."""
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

ITEMS = 'branding/mascot-models/new-sheets-2026-12-05/premium-items-only-12-587289.jpg'
COBRAS = 'branding/mascot-models/new-sheets-2026-12-05/premium-cobra-12-587288.jpg'
OUT = 'app/src/main/res/drawable-nodpi/'
NAMES = ['crown', 'dragonhorn', 'wizard', 'kabuto', 'halo', 'wings', 'royalcape', 'gmonocle', 'necklace', 'shoulders', 'goldglasses', 'pharaoh']
# (shop id, slot, anchor): anchor 'bottom' = y is the item's bottom edge (hats), 'top' = its top edge
META = {
    'crown': ('cobra_g_crown', 'HAT', 'bottom'), 'dragonhorn': ('cobra_g_dragonhorn', 'HAT', 'bottom'), 'wizard': ('cobra_g_wizard', 'HAT', 'bottom'),
    'kabuto': ('cobra_g_kabuto', 'HAT', 'bottom'), 'halo': ('cobra_g_halo', 'HALO', 'bottom'), 'wings': ('cobra_g_wings', 'WINGS', 'top'),
    'royalcape': ('cobra_g_royalcape', 'BEHIND', 'top'), 'gmonocle': ('cobra_g_monocle', 'EYES', 'top'), 'necklace': ('cobra_g_necklace', 'NECK', 'top'),
    'shoulders': ('cobra_g_shoulders', 'SHOULDERS', 'top'), 'goldglasses': ('cobra_g_glasses', 'EYES', 'top'), 'pharaoh': ('cobra_g_pharaoh', 'HAT', 'bottom'),
}


def mask_of(cell):
    d = 255.0 - cell.min(axis=2)
    m = ndi.binary_opening(d > 22, iterations=1)
    m = ndi.binary_fill_holes(ndi.binary_closing(m, iterations=2)) & (cell.min(axis=2) < 238)
    lab, n = ndi.label(m)
    if n > 1:
        sizes = ndi.sum(m, lab, range(1, n + 1))
        m = np.isin(lab, [i + 1 for i, s in enumerate(sizes) if s >= 40])
    return m, d


def hood(m):
    ys = np.nonzero(m.any(axis=1))[0]
    top, bottom = ys.min(), ys.max()
    end = top + int((bottom - top) * 0.45)

    def run(y):
        best = start = bs = 0
        start = -1
        row = np.append(m[y], False)
        for x, on in enumerate(row):
            if on and start < 0: start = x
            if not on and start >= 0:
                if x - start > best: best, bs = x - start, start
                start = -1
        return best, bs
    mx = ms = 0
    for y in range(top, end + 1):
        r, s = run(y)
        if r > mx: mx, ms = r, s
    ht = top
    for y in range(top, end + 1):
        if run(y)[0] >= mx * 0.7: ht = y; break
    return ht, float(mx), ms + mx / 2.0


def worn_boxes(co, cw, ch):
    """Where each item sits on the cobra: the plain cobra is the per-pixel MEDIAN of the 12 cells (an item is only in one cell), the item = what differs."""
    cells = [co[(i // 4) * ch:(i // 4 + 1) * ch, (i % 4) * cw:(i % 4 + 1) * cw] for i in range(12)]
    med = np.median(np.stack(cells), axis=0)
    boxes = []
    for name, cell in zip(NAMES, cells):
        diff = np.abs(cell - med).max(axis=2) > 45
        diff = ndi.binary_opening(diff, iterations=1)
        lab, n = ndi.label(ndi.binary_closing(diff, iterations=3))
        sizes = ndi.sum(diff, lab, range(1, n + 1))
        keep = [k + 1 for k, sz in enumerate(sizes) if sz >= 60]
        if name == 'pharaoh' and keep:      # the headdress only, not the little beard
            keep = [1 + int(np.argmax(sizes))]
        m = np.isin(lab, keep)
        ys, xs = np.nonzero(m)
        boxes.append((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    return med, boxes


if __name__ == '__main__':
    it = np.asarray(Image.open(ITEMS).convert('RGB')).astype(np.float32)
    co = np.asarray(Image.open(COBRAS).convert('RGB')).astype(np.float32)
    h, w, _ = it.shape
    cw, ch = w // 4, h // 3
    # the cobra is the same in every cell but each row of the grid sits a little differently: the hood top of a cell = its bottom edge - the cobra's height,
    # the height being measured on the cells that have no hat (so the hood is not hidden)
    def cell_of(img, k):
        return img[(k // 4) * ch:(k // 4 + 1) * ch, (k % 4) * cw:(k % 4 + 1) * cw]
    bottoms, hts, hws, cxs = {}, [], [], []
    for k in range(12):
        mk = mask_of(cell_of(co, k))[0]
        bottoms[k] = int(np.nonzero(mk.any(axis=1))[0].max())
        if NAMES[k] in ('necklace', 'goldglasses', 'shoulders', 'gmonocle', 'wings', 'royalcape'):
            t, wd, c = hood(mk)
            hts.append(bottoms[k] - t); hws.append(wd); cxs.append(c)
    H, hw, cx = float(np.median(hts)), float(np.median(hws)), float(np.median(cxs))
    print('cobra height', H, 'hood width', hw, 'centre x', cx)
    for i, name in enumerate(NAMES):
        cell = it[(i // 4) * ch:(i // 4 + 1) * ch, (i % 4) * cw:(i % 4 + 1) * cw]
        m, d = mask_of(cell)
        if name == 'pharaoh':   # drop the little beard piece (it is far below the headdress)
            lab, n = ndi.label(m)
            sizes = ndi.sum(m, lab, range(1, n + 1))
            m = lab == (1 + int(np.argmax(sizes)))
        alpha = np.where(m, 1.0, np.clip((d - 10) / 30.0, 0, 1) * ndi.binary_dilation(m, iterations=3))
        if name == 'necklace':   # the sheet draws a full ring: keep only the hanging lower part with the pendant
            ys0 = np.nonzero((alpha > 0.03).any(axis=1))[0]
            cut = ys0.min() + int((ys0.max() - ys0.min()) * 0.38)
            alpha[:cut] = 0
        ys, xs = np.nonzero(alpha > 0.03)
        box = (xs.min() - 2, ys.min() - 2, xs.max() + 3, ys.max() + 3)
        pic = Image.fromarray(np.dstack([cell, alpha * 255]).astype(np.uint8), 'RGBA').crop(box)
        pic.save(OUT + 'r_acc_g_' + name + '.webp', 'WEBP', quality=92, method=6)
        sid, slot, anchor = META[name]
        wb = box
        edge = wb[3] if anchor == 'bottom' else wb[1]
        width = (wb[2] - wb[0]) / hw
        y = (edge - (bottoms[i] - H)) / hw
        dx = ((wb[0] + wb[2]) / 2.0 - cx) / hw
        fb = ', true' if anchor == 'bottom' else ''
        print('        "%s" to Spec("r_acc_g_%s", Slot.%s, %.2ff, %.2ff%s%s),' % (sid, name, slot, width, y, fb, (', dx = %.2ff' % dx) if abs(dx) > 0.03 else ''), pic.size, 'worn box', wb)
