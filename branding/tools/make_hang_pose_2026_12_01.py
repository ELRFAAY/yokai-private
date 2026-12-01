"""Cuts the 'hanging from the top edge' pose (S03 sheet, cell 4: hand holds a line, body hangs below, speech bubble lower left) into
app/src/main/res/drawable-nodpi/r_hang.webp: white background -> transparent, the speech bubble removed, the black line removed
except where it is the hood's own top. The line = the top edge of the phone, so the picture is placed with its TOP on the screen top.
Run from repo root (Pillow, numpy, scipy)."""
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

SRC = 'branding/mascot-models/new-sheets-2026-11-29/S03_peek-with-bubbles-4.jpg'
X0, Y0, X1, Y1 = 700, 392, 1376, 768
LINE_Y = (429, 437)
HAND = (955, 1036)       # keep the line pixels only under/around the hand and over the hood
HOOD = (1040, 1296)

im = np.asarray(Image.open(SRC).convert('RGB')).astype(int)
a = im[Y0:Y1, X0:X1]
white = (a.min(2) > 225)
dark = a.sum(2) < 330
# 1) line outside hand and hood
for x in range(a.shape[1]):
    gx = x + X0
    if HAND[0] <= gx <= HAND[1] or HOOD[0] <= gx <= HOOD[1]:
        continue
    dark[LINE_Y[0] - Y0:LINE_Y[1] - Y0, x] = False
solid = ~white
solid[LINE_Y[0] - Y0:LINE_Y[1] - Y0, :HAND[0] - X0] = False
solid[LINE_Y[0] - Y0:LINE_Y[1] - Y0, HOOD[1] - X0:] = False
# 2) components of the non-white drawing: keep the biggest (the dragon with hand), drop bubble/line leftovers
lab, n = ndi.label(ndi.binary_dilation(solid, iterations=1))
sizes = ndi.sum(np.ones_like(lab), lab, range(1, n + 1))
keep = lab == (1 + int(np.argmax(sizes)))
keep &= solid | ndi.binary_fill_holes(keep) & ~white
alpha = np.where(keep, 255, 0).astype(np.uint8)
# soft edge: un-blend from white on the antialiased rim
rgb = a.copy()
edge = keep & ndi.binary_dilation(~keep, iterations=2)
rgb = np.clip(rgb, 0, 255).astype(np.uint8)
out = np.dstack([rgb, alpha])
ys, xs = np.nonzero(alpha)
out = out[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
pic = Image.fromarray(out, 'RGBA')
k = 360 / pic.height
pic = pic.resize((round(pic.width * k), 360), Image.LANCZOS)
pic.save('app/src/main/res/drawable-nodpi/r_hang.webp', 'WEBP', quality=90, method=6)
print(pic.size)
