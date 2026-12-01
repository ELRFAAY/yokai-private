"""r_mst_<name>.webp = every reaction sticker (r_re_<name>) re-set on the 384 px mascot canvas so that the LITTLE MASCOT can turn into it at his own size
(owner 1 Dec: no big sticker popping over the screen, the dragon himself changes). Scale: sticker bbox height = the bbox height of r_mascot_happy
(the same dragon size), centred, bottom on the same floor line; capped to the canvas width. Run from the repo root (Pillow, numpy)."""
import glob
import os

import numpy as np
from PIL import Image

D = 'app/src/main/res/drawable-nodpi/'


def bbox(im):
    ys, xs = np.nonzero(np.asarray(im)[..., 3] > 8)
    return xs.min(), ys.min(), xs.max() + 1, ys.max() + 1


if __name__ == '__main__':
    ref = Image.open(D + 'r_mascot_happy.webp').convert('RGBA')
    rx0, ry0, rx1, ry1 = bbox(ref)
    for f in sorted(glob.glob(D + 'r_re_*.webp')):
        name = os.path.basename(f)[5:-5]
        im = Image.open(f).convert('RGBA')
        im = im.crop(bbox(im))
        k = min((ry1 - ry0) / im.height, 380 / im.width)
        im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
        cv = Image.new('RGBA', (384, 384), (0, 0, 0, 0))
        cv.alpha_composite(im, ((384 - im.width) // 2, ry1 - im.height))
        cv.save(D + 'r_mst_%s.webp' % name, 'WEBP', quality=90, method=6)
        print(name, im.size)
