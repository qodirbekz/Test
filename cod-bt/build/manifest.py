"""Add multi-touch and Bluetooth permission lines to a MIDlet manifest.

Usage: python3 manifest.py <in.jar> <out MANIFEST.MF>
"""
import sys
import zipfile

man = zipfile.ZipFile(sys.argv[1]).read("META-INF/MANIFEST.MF").decode("latin-1")
man = man.replace("\r\n", "\n").rstrip("\n")
if "Nokia-UI-Enhancement" not in man:
    # J2ME Loader reports each finger separately only with this line
    man += "\nNokia-UI-Enhancement: EnableMultiPointTouchEvents"
if "MIDlet-Permissions" not in man:
    man += ("\nMIDlet-Permissions-Opt: javax.microedition.io.Connector.bluetooth.client,"
            " javax.microedition.io.Connector.bluetooth.server")
open(sys.argv[2], "wb").write((man.replace("\n", "\r\n") + "\r\n\r\n").encode("latin-1"))
