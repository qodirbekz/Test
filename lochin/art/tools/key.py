"""Cut sprites from a flat magenta or green background."""
import numpy as np
from PIL import Image
from scipy import ndimage as nd


def cut(path, erode=2):
    """RGBA float image: background removed, colour spill removed from the edges."""
    a = np.asarray(Image.open(path).convert("RGB")).astype(np.float32)
    c = np.median(np.concatenate([a[:40, :40].reshape(-1, 3), a[-40:, -40:].reshape(-1, 3)]), axis=0)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    green = c[1] > 128
    # how much of the key colour a pixel holds
    k = g - np.maximum(r, b) if green else np.minimum(r, b) - g
    full = c[1] - max(c[0], c[2]) if green else min(c[0], c[2]) - c[1]
    t = np.clip(k / full, 0, 1)
    alpha = np.clip((0.62 - t) / 0.4, 0, 1)
    # purple and dark green parts inside the object are not background: only what connects to it is
    bg = nd.binary_propagation(t > 0.8, mask=t > 0.25)
    near = nd.binary_dilation(bg, iterations=6)
    if green:
        near[:] = True  # nothing in these pictures is green, so every green pixel is background
    alpha = np.where(near, alpha, 1)
    alpha[bg & (t > 0.62)] = 0
    alpha[nd.binary_dilation(t > 0.7, iterations=2)] = 0  # holes inside the object
    out = a.copy()
    if green:
        out[..., 1] = np.where(near, np.minimum(g, np.maximum(r, b)), g)
    else:
        m = np.where(near, np.clip(np.minimum(r, b) - g, 0, 255), 0)
        out[..., 0] = r - m * 0.9
        out[..., 2] = b - m * 0.9
    if erode:
        alpha = nd.grey_erosion(alpha, size=(erode * 2 + 1,) * 2)
    return np.dstack([np.clip(out, 0, 255), alpha * 255])


def pieces(im, least=0.0006):
    """Bounding boxes of separate objects, biggest first: (x0, y0, x1, y1, mask)."""
    lab, n = nd.label(im[..., 3] > 100, structure=np.ones((3, 3)))
    size = nd.sum(np.ones_like(lab), lab, range(1, n + 1))
    res = []
    for i, s in nd_slices(lab):
        if size[i - 1] > lab.size * least:
            res.append((s[1].start, s[0].start, s[1].stop, s[0].stop, i))
    return lab, res


def nd_slices(lab):
    return [(i + 1, s) for i, s in enumerate(nd.find_objects(lab)) if s]


def shrink(im, w, h):
    """Area average with premultiplied alpha."""
    p = im.copy()
    p[..., :3] *= p[..., 3:] / 255
    ch = [Image.fromarray(p[..., i].astype(np.float32), "F").resize((w, h), Image.BOX if w * 3 < im.shape[1] else Image.LANCZOS) for i in range(4)]
    q = np.dstack([np.asarray(c) for c in ch])
    al = np.clip(q[..., 3:], 0, 255)
    rgb = np.where(al > 1, q[..., :3] * 255 / np.maximum(al, 1), 0)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), al]).round().astype(np.uint8), "RGBA")
