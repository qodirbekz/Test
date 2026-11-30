"""Write a smaller copy of a J2ME jar without changing what the game sees.

- PNG files, and PNGs inside the game's image pack (/i0: entries of
  [3-byte length][PNG], ended by 0xFF), are re-encoded with zopflipng in
  lossless mode: same pixels, metadata chunks dropped.
- Every entry is deflated with zopfli.
- Entry names and order are kept. The jar has both a file "a" and a
  folder "a/", so it is written directly as a zip, never via a folder.

Usage: python3 shrink.py <in.jar> <out.jar> [name=replacement-file ...]
"""
import struct
import sys
import time
import zipfile
import zlib

import zopfli.png
import zopfli.zlib

PNG_MAGIC = b"\x89PNG\r\n\x1a\n"


def optimize_png(data):
    try:
        out = zopfli.png.optimize(data, lossy_transparent=False, lossy_8bit=False)
    except Exception:
        return data
    return out if len(out) < len(data) else data


def is_pack(data):
    if len(data) < 12 or data[0] == 0xFF:
        return False
    p = 0
    seen = 0
    while p < len(data) and data[p] != 0xFF:
        n = data[p] << 16 | data[p + 1] << 8 | data[p + 2]
        p += 3
        if n and data[p:p + 8] != PNG_MAGIC:
            return False
        seen += n > 0
        p += n
    return seen > 0 and p == len(data) - 1


def optimize_pack(data):
    out = bytearray()
    p = 0
    while data[p] != 0xFF:
        n = data[p] << 16 | data[p + 1] << 8 | data[p + 2]
        img = data[p + 3:p + 3 + n]
        p += 3 + n
        if n:
            img = optimize_png(img)
        if len(img) >= 1 << 24 or len(img) > 99000:
            raise ValueError("image too big for the game's loader")
        out += bytes((len(img) >> 16, (len(img) >> 8) & 255, len(img) & 255)) + img
    out.append(0xFF)
    return bytes(out)


def raw_deflate(data):
    z = zopfli.zlib.compress(data, numiterations=15)
    return z[2:-4]  # strip zlib header and adler32


def dos_time(t):
    y, mo, d, h, mi, s = t
    return ((h << 11) | (mi << 5) | (s // 2)), (((y - 1980) << 9) | (mo << 5) | d)


def main():
    src, dst = sys.argv[1], sys.argv[2]
    repl = {}
    for a in sys.argv[3:]:
        k, v = a.split("=", 1)
        repl[k] = open(v, "rb").read()
    zin = zipfile.ZipFile(src)
    out = open(dst, "wb")
    central = []
    before = after = 0
    t0 = time.time()
    for info in zin.infolist():
        name = info.filename
        data = repl.pop(name) if name in repl else zin.read(info)
        before += info.compress_size
        if not name.endswith("/") and not name.endswith(".class"):
            if data[:8] == PNG_MAGIC:
                data = optimize_png(data)
            elif is_pack(data):
                data = optimize_pack(data)
        crc = zlib.crc32(data) & 0xFFFFFFFF
        comp = raw_deflate(data) if data else b""
        method = 8
        if len(comp) >= len(data):
            comp, method = data, 0
        tm, dt = dos_time(info.date_time)
        nb = name.encode("utf-8")
        off = out.tell()
        out.write(struct.pack("<IHHHHHIIIHH", 0x04034B50, 20, 0, method, tm, dt,
                              crc, len(comp), len(data), len(nb), 0))
        out.write(nb)
        out.write(comp)
        central.append((nb, method, tm, dt, crc, len(comp), len(data), off))
        after += len(comp)
    if repl:
        raise SystemExit("not in jar: %s" % ", ".join(repl))
    cd = out.tell()
    for nb, method, tm, dt, crc, cs, us, off in central:
        out.write(struct.pack("<IHHHHHHIIIHHHHHII", 0x02014B50, 20, 20, 0, method, tm, dt,
                              crc, cs, us, len(nb), 0, 0, 0, 0, 0, off))
        out.write(nb)
    end = out.tell()
    out.write(struct.pack("<IHHHHIIH", 0x06054B50, 0, 0, len(central), len(central),
                          end - cd, cd, 0))
    out.close()
    print("entries %d, data %d -> %d bytes (%.1f%%), %.0fs" % (
        len(central), before, after, 100.0 * (before - after) / before, time.time() - t0))


if __name__ == "__main__":
    main()
