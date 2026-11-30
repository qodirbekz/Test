"""Zip a J2ME jar with META-INF/MANIFEST.MF as the first entry.

Adds Bluetooth permission lines (used by real phones, ignored by
J2ME Loader) and turns on multi-touch for J2ME Loader. Keeps MIDlet-Name and Vendor so save data stays.

Usage: python3 pack.py <dir> <out.jar>
"""
import os
import sys
import zipfile

src, out = sys.argv[1], sys.argv[2]
man_path = os.path.join(src, "META-INF", "MANIFEST.MF")
man = open(man_path, "rb").read().decode("latin-1").replace("\r\n", "\n").rstrip("\n")
if "MIDlet-Permissions" not in man:
    man += ("\nMIDlet-Permissions-Opt: javax.microedition.io.Connector.bluetooth.client,"
            " javax.microedition.io.Connector.bluetooth.server")
if "Nokia-UI-Enhancement" not in man:
    # J2ME Loader reports each finger separately only with this line
    man += "\nNokia-UI-Enhancement: EnableMultiPointTouchEvents"
man = man.replace("\n", "\r\n") + "\r\n\r\n"

with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("META-INF/MANIFEST.MF", man.encode("latin-1"))
    for root, _, files in os.walk(src):
        for name in sorted(files):
            full = os.path.join(root, name)
            rel = os.path.relpath(full, src).replace(os.sep, "/")
            if rel == "META-INF/MANIFEST.MF":
                continue
            z.write(full, rel)
print("wrote", out)
