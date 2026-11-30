"""Change the game's frame time in b.class.

b.run() sleeps until 55 ms have passed since the last frame (about 18 FPS).
The value is the CONSTANT_Long 55 in the constant pool, used only there.
This rewrites that constant in place, so nothing else in the class moves.

Usage: python3 patch_fps.py <b.class> <frame_ms>
"""
import struct
import sys

path, frame_ms = sys.argv[1], int(sys.argv[2])
data = bytearray(open(path, "rb").read())

count = struct.unpack(">H", data[8:10])[0]
pos = 10
idx = 1
hits = []
while idx < count:
    tag = data[pos]
    if tag == 1:  # Utf8
        ln = struct.unpack(">H", data[pos + 1:pos + 3])[0]
        pos += 3 + ln
    elif tag in (3, 4):  # Integer, Float
        pos += 5
    elif tag in (5, 6):  # Long, Double: two slots
        if tag == 5 and struct.unpack(">q", data[pos + 1:pos + 9])[0] == 55:
            hits.append(pos)
        pos += 9
        idx += 1
    elif tag in (7, 8, 16):  # Class, String, MethodType
        pos += 3
    elif tag in (9, 10, 11, 12, 18):  # refs, NameAndType, InvokeDynamic
        pos += 5
    elif tag == 15:  # MethodHandle
        pos += 4
    else:
        sys.exit("unknown constant tag %d" % tag)
    idx += 1

if len(hits) != 1:
    sys.exit("expected exactly one long 55 constant, found %d" % len(hits))
data[hits[0] + 1:hits[0] + 9] = struct.pack(">q", frame_ms)
open(path, "wb").write(data)
print("frame time %d ms (~%.1f FPS)" % (frame_ms, 1000.0 / frame_ms))
