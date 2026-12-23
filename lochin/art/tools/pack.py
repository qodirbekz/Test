"""Turn the generated pictures into game files.

Usage: python3 pack.py <folder with the pictures> <index file "NN name"> <res dir> <Atlas.java>
Characters are cut into parts with two joints each (A = pivot, B = far end), so the game can move them.
"""
import math
import os
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from key import cut, pieces, shrink

SRC, IDX, RES, JAVA = sys.argv[1:5]
NAME = {l.split()[0]: os.path.join(SRC, l.split()[1]) for l in open(IDX)}

# sheet, atlas, units per source pixel, pixels per unit, parts: (id, A, B)
# order for people: head torso uarm farm thigh shin extra; torso also has near shoulder, far shoulder, near hip, far hip
PEOPLE = {
    "HERO": ("82", 40 / 2143, [
        ("HEAD", (530, 590), (560, 330)), ("TORSO", (1345, 880), (1395, 190)), ("UARM", (465, 945), (390, 1262)),
        ("FARM", (935, 908), (980, 1290)), ("THIGH", (1795, 895), (1765, 1330)), ("SHIN", (2215, 870), (2240, 1318)),
        ("X", (1874, 430), (2270, 410))], [(1232, 350), (1490, 350), (1335, 880), (1475, 850)], 1424),
    "THUG": ("79", 38 / 1874, [
        ("HEAD", (574, 533), (640, 330)), ("TORSO", (1310, 772), (1384, 160)), ("UARM", (601, 985), (552, 1275)),
        ("FARM", (1039, 990), (1091, 1335)), ("THIGH", (1621, 990), (1586, 1376)), ("SHIN", (2113, 974), (2097, 1349)),
        ("X", (1893, 446), (2386, 446))], [(1240, 315), (1470, 320), (1300, 770), (1440, 750)], 1455),
    "GUN": ("58", 39 / 1950, [
        ("HEAD", (680, 530), (760, 330)), ("TORSO", (1320, 832), (1378, 205)), ("UARM", (655, 930), (576, 1236)),
        ("FARM", (1030, 905), (1080, 1320)), ("THIGH", (1712, 915), (1650, 1315)), ("SHIN", (2104, 920), (2085, 1370)),
        ("X", (1905, 480), (2400, 385))], [(1222, 356), (1470, 350), (1330, 832), (1460, 815)], 1443),
    "HEAVY": ("77", 45 / 2068, [
        ("HEAD", (552, 544), (620, 330)), ("TORSO", (1290, 865), (1336, 190)), ("UARM", (440, 960), (403, 1346)),
        ("FARM", (928, 952), (1009, 1360)), ("THIGH", (1771, 925), (1703, 1360)), ("SHIN", (2247, 952), (2192, 1333)),
        ("X", (2165, 427), (2165, 760))], [(1150, 373), (1520, 380), (1268, 865), (1440, 850)], 1457),
    "ZULMAT": ("75", 48 / 1831, [
        ("HEAD", (484, 540), (560, 330)), ("TORSO", (1305, 734), (1327, 190)), ("UARM", (484, 993), (424, 1306)),
        ("FARM", (1015, 1006), (1064, 1333)), ("THIGH", (1686, 993), (1618, 1360)), ("SHIN", (2203, 979), (2198, 1346)),
        ("X", (2198, 163), (2090, 800))], [(1210, 326), (1440, 330), (1292, 734), (1420, 720)], 1452),
}
GAIN = {"HERO": 1.5, "THUG": 1.55, "GUN": 1.45, "HEAVY": 1.35, "ZULMAT": 1.45}
EAGLE = ("78", 30 / 620, [("EHEAD", (454, 476), (700, 300)), ("EBODY", (1330, 470), (1330, 600)), ("ETAIL", (2166, 164), (2060, 500)),
    ("EWINGL", (994, 926), (500, 800)), ("EWINGR", (1476, 930), (2300, 760)), ("ELEG", (1272, 934), (1340, 1400))])
# single objects: id, sheet, a point inside, anchor (fraction of the box), width in units, height in units or None
OBJ = [("LANTERN", "36", (420, 400), (0.5, 0.865), 15, None), ("LAMP", "36", (1160, 400), (0.5, 1), 13.5, None),
    ("AC", "36", (1900, 500), (0.5, 1), 36, None), ("TANK", "36", (420, 1300), (0.5, 0.985), 27, None),
    ("DOME", "36", (1160, 1400), (0.5, 0.96), 40, None), ("SHARD", "36", (1900, 1300), (0.5, 0.5), 5.4, None),
    ("GENER", "34", (400, 550), (0.5, 0.98), 48, None), ("BROKEN", "34", (1160, 600), (0.5, 0.98), 48, None),
    ("CAGE", "34", (1950, 500), (0.5, 1), 46, 50), ("HEART", "34", (400, 1300), (0.5, 0.5), 11, None),
    ("BOMB", "34", (1150, 1350), (0.45, 0.6), 11, None), ("BEAM", "33", (1950, 1300), (0.5, 0.06), 90, 15),
    ("DRONE", "69", (1000, 950), (0.5, 0.62), 31, None), ("SCARED", "22", (560, 800), (0.5, 0.985), 17, None),
    ("HAPPY", "22", (2150, 800), (0.5, 0.985), 21, None)]
PPU = {"o": 4.0, "e": 3.2}


def bright(c, gain):
    """People are small on the screen: lift the middle tones and the colours, keep the ink dark."""
    rgb = c[..., :3] / 255
    m = rgb.mean(axis=2, keepdims=True)
    rgb = m + (rgb - m) * 1.15
    c[..., :3] = np.clip(rgb, 0, 1) ** (1 / gain) * 255


def trim_part(im, lab, box, scale, gain=1.0):
    x0, y0, x1, y1, i = box
    c = im[y0:y1, x0:x1].copy()
    bright(c, gain)
    c[..., 3] *= lab[y0:y1, x0:x1] == i
    w, h = max(1, round((x1 - x0) * scale)), max(1, round((y1 - y0) * scale))
    return shrink(c, w, h), w / (x1 - x0), h / (y1 - y0)


def find(ps, lab, pt):
    best = min(ps, key=lambda p: 0 if p[0] <= pt[0] <= p[2] and p[1] <= pt[1] <= p[3] else
               abs(pt[0] - (p[0] + p[2]) / 2) + abs(pt[1] - (p[1] + p[3]) / 2))
    return best


def atlas(items, name):
    """Shelf packing; items: (image, meta). Returns meta with positions."""
    items = sorted(items, key=lambda t: -t[0].height)
    W = max(256, max(i.width for i, _ in items) + 2)
    x = y = sh = 0
    pos = []
    for im, m in items:
        if x + im.width + 1 > W:
            x, y, sh = 0, y + sh + 1, 0
        pos.append((x, y))
        x += im.width + 1
        sh = max(sh, im.height)
    A = Image.new("RGBA", (W, y + sh))
    for (im, m), p in zip(items, pos):
        A.paste(im, p)
    save_png(A, name)
    return [(m, p[0], p[1], im.width, im.height) for (im, m), p in zip(items, pos)]


def save_png(im, name, colors=None):
    p = os.path.join(RES, name)
    if colors:
        im = im.quantize(colors, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    im.save(p, optimize=True)


def person(k):
    sheet, u, parts, sockets, sole = PEOPLE[k]
    im = cut(NAME[sheet])
    lab, ps = pieces(im)
    sc = u * PPU["o"]
    out = []
    for pid, a, b in parts:
        box = find(ps, lab, a)
        pic, fx, fy = trim_part(im, lab, box, sc, GAIN[k])
        ln = math.hypot(b[0] - a[0], b[1] - a[1]) * u
        ang = math.atan2(b[0] - a[0], b[1] - a[1])
        if pid == "TORSO":
            ang = 0
        out.append((pic, (k + "_" + pid, (a[0] - box[0]) * fx, (a[1] - box[1]) * fy, ang, ln, PPU["o"])))
    a = parts[1][1]
    neck = parts[1][2]
    rig = [(p[0] - a[0]) * u for p in [neck] + sockets], [(a[1] - p[1]) * u for p in [neck] + sockets]
    sh = parts[5]
    return k, out, rig, (sole - sh[2][1]) * u


def eagle():
    sheet, u, parts = EAGLE
    im = cut(NAME[sheet])
    lab, ps = pieces(im)
    out = []
    for pid, a, b in parts:
        box = find(ps, lab, a)
        pic, fx, fy = trim_part(im, lab, box, u * PPU["e"], 1.25)
        out.append((pic, (pid, (a[0] - box[0]) * fx, (a[1] - box[1]) * fy, 0, 0, PPU["e"])))
    return out


def objects(sheet):
    im = cut(NAME[sheet])
    lab, ps = pieces(im)
    out = []
    for pid, sh, pt, an, wu, hu in OBJ:
        if sh != sheet:
            continue
        x0, y0, x1, y1, i = find(ps, lab, pt)
        c = im[y0:y1, x0:x1].copy()
        w = round(wu * PPU["o"])
        h = round(hu * PPU["o"]) if hu else round((y1 - y0) * w / (x1 - x0))
        out.append((shrink(c, w, h), (pid, an[0] * w, an[1] * h, 0, h / PPU["o"], PPU["o"])))
    return out


WARM = np.array([255, 196, 104], np.float32)


def walls():
    """2 x 2 windows, dark and lit from inside."""
    a = np.asarray(Image.open(NAME["55"]).convert("RGB")).astype(np.float32)
    k = 2048 / 680
    lit = a.copy()
    for cx in (72, 412):
        for cy, bar in ((111, 143), (451, 483)):
            x0, x1, y0, y1 = [int(v * k) for v in (cx, cx + 197, cy, cy + 121)]
            g = a[y0:y1, x0:x1]
            lum = g.mean(axis=2, keepdims=True)
            lum = (lum - lum.min()) / (np.percentile(lum, 98) - lum.min())
            yy = np.linspace(1.08, 0.78, y1 - y0)[:, None, None]
            w = WARM * yy * (0.72 + 0.34 * np.clip(lum, 0, 1))
            keep = np.zeros(g.shape[:2], bool)
            for bx in (53, 154):
                keep[:, int((bx - 3.5) * k):int((bx + 3.5) * k)] = True
            by = bar - cy
            keep[int((by - 3.5) * k):int((by + 3.5) * k)] = True
            lit[y0:y1, x0:x1] = np.where(keep[..., None], g * 0.75, w)
    out(a, "w0.jpg")
    out(lit, "w1.jpg")
    a = np.asarray(Image.open(NAME["47"]).convert("RGB")).astype(np.float32)
    lit = a.copy()
    for cx in (117, 457):
        for cy in (108, 448):
            x0, x1, y0, y1 = [int(v * k) for v in (cx, cx + 105, cy, cy + 127)]
            g = a[y0:y1, x0:x1]
            m = np.clip((58 - g.max(axis=2, keepdims=True)) / 18, 0, 1)
            yy = np.linspace(1.05, 0.8, y1 - y0)[:, None, None]
            lit[y0:y1, x0:x1] = g * (1 - m) * 1 + WARM * yy * m
    out(a * 0.82, "w2.jpg")
    out(np.where(lit == a, a * 0.82, lit), "w3.jpg")


def out(a, name, size=(400, 400), q=84):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize(size, Image.LANCZOS).save(os.path.join(RES, name), quality=q, optimize=True)


def edge():
    a = cut(NAME["49"], 0)
    rows = np.where((a[..., 3] > 200).mean(axis=1) > 0.985)[0]
    c = a[rows[0] + 6:rows[-1] - 4, :, :3]
    im = Image.fromarray(np.clip(c, 0, 255).astype(np.uint8)).resize((440, 64), Image.LANCZOS)
    im.save(os.path.join(RES, "edge.jpg"), quality=88, optimize=True)


def skyline(n, name, frac, w=960):
    a = cut(NAME[n], 1)
    rows = np.where((a[..., 3] > 128).any(axis=1))[0]
    y0 = rows[0]
    h = int((a.shape[0] - y0) * frac)
    c = a[y0:y0 + h]
    p = shrink(c, w, round(h * w / a.shape[1]))
    q = np.asarray(p).astype(np.float32)
    g = q[..., :3].mean(axis=2)
    lo, hi = np.percentile(g[q[..., 3] > 200], [2, 99])
    g = np.clip((g - lo) / (hi - lo), 0, 1)
    al = q[..., 3]
    # 28 shades and 4 steps of transparency are enough
    lv = np.round(g * 27) / 27 * 255
    al = np.round(al / 85) * 85
    lv[al == 0] = 0
    # red = shade, alpha = coverage; stored as a palette picture
    im = Image.fromarray(np.dstack([lv, lv, lv, al]).astype(np.uint8), "RGBA")
    im.quantize(116, method=Image.Quantize.FASTOCTREE, dither=0).save(os.path.join(RES, name), optimize=True)


def picture(args):
    n, name, w, h, q = args
    im = Image.open(NAME[n]).convert("RGB")
    W, H = im.size
    if W * h > H * w:
        d = (W - H * w / h) / 2
        im = im.crop((int(d), 0, int(W - d), H))
    im.resize((w, h), Image.LANCZOS).save(os.path.join(RES, name), quality=q, optimize=True, progressive=False)


def lab_scene():
    """Scene 2 came out with the wrong scientist: put our Laylo and Temur in front of the blurred laboratory."""
    W, H = 1600, 900
    bg = Image.open(NAME["25"]).convert("RGB").resize((W, H), Image.LANCZOS)
    a = np.asarray(bg).astype(np.float32)
    # hide the two men: stretch the wall around them, then blur
    soft = np.asarray(bg.filter(ImageFilter.GaussianBlur(60))).astype(np.float32) * np.array([0.42, 0.55, 0.62])
    m = np.zeros((H, W), np.float32)
    m[:, 170:790] = 1
    m[:, 900:1540] = 1
    m = np.asarray(Image.fromarray((m * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(45))).astype(np.float32)[..., None] / 255
    a = a * (1 - m) + soft * m
    base = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).convert("RGBA")
    for n, x, flip, h in (("24", 500, False, 1240), ("30", 1190, True, 1260)):
        im = cut(NAME[n])
        ys, xs = np.where(im[..., 3] > 100)
        im = im[ys.min():ys.max(), xs.min():xs.max()]
        s = shrink(im, round(im.shape[1] * h / im.shape[0]), h)
        q = np.asarray(s).astype(np.float32)
        g = np.linspace(0, 1, q.shape[1])[None, :, None]
        if flip:
            q = q[:, ::-1]
            g = 1 - g
        light = 0.52 + 0.5 * g  # lit from the core in the middle
        q[..., :3] *= light * np.array([0.72, 1.0, 1.08])
        s = Image.fromarray(np.clip(q, 0, 255).astype(np.uint8), "RGBA")
        base.alpha_composite(s, (x - s.width // 2, 95))
    d = np.asarray(base.convert("RGB")).astype(np.float32)
    d *= np.clip(1.25 - np.linspace(0, 1, H) * 0.75, 0.3, 1)[:, None, None]
    Image.fromarray(np.clip(d, 0, 255).astype(np.uint8)).resize((800, 450), Image.LANCZOS).save(os.path.join(RES, "s2.jpg"), quality=80, optimize=True)


PICS = [("56", "k0.jpg", 640, 360, 80), ("45", "k1.jpg", 640, 360, 80), ("44", "k2.jpg", 640, 360, 80), ("43", "k3.jpg", 640, 360, 80),
    ("52", "k4.jpg", 640, 360, 80), ("32", "s0.jpg", 800, 450, 78), ("18", "s1.jpg", 800, 450, 78), ("14", "s3.jpg", 800, 450, 78),
    ("19", "s4.jpg", 800, 450, 78), ("31", "s5.jpg", 800, 450, 78), ("21", "s6.jpg", 800, 450, 78), ("12", "s7.jpg", 800, 450, 78),
    ("08", "s8.jpg", 800, 450, 78), ("01", "s9.jpg", 800, 450, 78), ("02", "s10.jpg", 800, 450, 78), ("10", "t.jpg", 960, 540, 80)]


def icon():
    im = Image.open(NAME["07"]).convert("RGB")
    im.resize((96, 96), Image.LANCZOS).save(os.path.join(RES, "icon.png"), optimize=True)


def job(j):
    f, a = j
    return globals()[f](*a)


if __name__ == "__main__":
    os.makedirs(RES, exist_ok=True)
    jobs = [("person", (k,)) for k in PEOPLE] + [("eagle", ())] + [("objects", (s,)) for s in ("36", "34", "33", "69", "22")] + \
        [("walls", ()), ("edge", ()), ("skyline", ("41", "f0.png", 0.85)), ("skyline", ("50", "f1.png", 0.8)), ("skyline", ("51", "f2.png", 0.8)), ("lab_scene", ()), ("icon", ())] + \
        [("picture", (p,)) for p in PICS]
    with ProcessPoolExecutor(4) as e:
        r = list(e.map(job, jobs))
    meta, rigs = [], []
    order = list(PEOPLE)
    for i, (k, items, rig, sole) in enumerate(r[:5]):
        meta += [(i,) + m for m in atlas(items, "c%d.png" % i)]
        rigs.append((k, rig, sole))
    meta += [(5,) + m for m in atlas(r[5], "c5.png")]
    meta += [(6,) + m for m in atlas([x for l in r[6:11] for x in l], "c6.png")]
    f = lambda v: ("%.3f" % v).rstrip("0").rstrip(".") + "f"
    with open(JAVA, "w") as o:
        o.write("/** Generated by art/tools/pack.py: where every sprite is and where its joints are. */\nfinal class Atlas {\n")
        ids = [k + "_" + p for k in order for p in ("HEAD", "TORSO", "UARM", "FARM", "THIGH", "SHIN", "X")] + [p[0] for p in EAGLE[2]] + [q[0] for q in OBJ]
        by = {m[1][0]: m for m in meta}
        o.write("\tstatic final int " + ", ".join("%s = %d" % (n, i) for i, n in enumerate(ids) if i >= 35) + ";\n")
        o.write("\t/** Parts of a person: person * 7 + part. */\n\tstatic final int HEAD = 0, TORSO = 1, UARM = 2, FARM = 3, THIGH = 4, SHIN = 5, X = 6;\n")
        o.write("\tstatic final int N = %d;\n\t/** Atlas file, x, y, width, height. */\n\tstatic final short[] BOX = {\n" % len(ids))
        for n in ids:
            a, m, x, y, w, h = by[n]
            o.write("\t\t\t%d, %d, %d, %d, %d,\n" % (a, x, y, w, h))
        o.write("\t};\n\t/** Joint x, joint y (pixels), own angle, length or height (units), pixels per unit. */\n\tstatic final float[] GEO = {\n")
        for n in ids:
            m = by[n][1]
            o.write("\t\t\t" + ", ".join(f(v) for v in m[1:]) + ",\n")
        o.write("\t};\n\t/** Per person: neck, near shoulder, far shoulder, near hip, far hip as forward/up from the hip, then sole height. */\n\tstatic final float[][] RIG = {\n")
        for k, (rx, ry), sole in rigs:
            o.write("\t\t\t{" + ", ".join(f(rx[i]) + ", " + f(ry[i]) for i in range(5)) + ", " + f(sole) + "},\n")
        o.write("\t};\n\n\tprivate Atlas() {\n\t}\n}\n")
