#!/usr/bin/env bash
# Builds a patched copy of "Call of Duty Bluetooth" (m3gworks engine, J2ME):
#   - Bluetooth: buffered link (one packet per message instead of one per
#     byte), connection check with retries, time limits on phone search
#   - on-screen touch controls for the match and the menus
#   - smaller jar: Thumbs.db removed, lossless PNG re-encoding, zopfli
#
# Usage: ./build.sh <original.jar> [out-dir]
# Needs: JDK 11+, python3, curl and pip (downloads ASM and zopfli once).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SRC_JAR="$(realpath "$1")"
OUT="$(realpath -m "${2:-$HERE/out}")"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

TOOLS="$HERE/.tools"
mkdir -p "$TOOLS" "$OUT"
for a in asm asm-tree; do
	for try in 1 2 3 4 5; do
		[ -f "$TOOLS/$a.jar" ] && break
		curl -sSfL -o "$TOOLS/$a.jar.part" \
			"https://repo1.maven.org/maven2/org/ow2/asm/$a/9.7/$a-9.7.jar" \
			&& mv "$TOOLS/$a.jar.part" "$TOOLS/$a.jar" || sleep 2
	done
	[ -f "$TOOLS/$a.jar" ] || { echo "could not download $a"; exit 1; }
done
[ -d "$TOOLS/py/zopfli" ] || python3 -m pip install -q --target "$TOOLS/py" zopfli==0.4.3
CP="$TOOLS/asm.jar:$TOOLS/asm-tree.jar"

mkdir -p "$WORK/new" "$WORK/new45" "$WORK/game" "$WORK/patched" "$WORK/tool"
javac -nowarn -cp "$CP" -d "$WORK/tool" "$HERE"/build/*.java

# 1. new classes, compiled against stubs, written as 45.3
javac --release 8 -XDstringConcat=inline -nowarn -implicit:none \
	-sourcepath "$HERE/stubs:$HERE/stubs/game" -d "$WORK/new" "$HERE"/src/*.java
REPL=()
for f in "$WORK"/new/*.class; do
	n="$(basename "$f")"
	java -cp "$CP:$WORK/tool" Downgrade "$f" "$WORK/new45/$n"
	REPL+=("$n=$WORK/new45/$n")
done

# 2. patch the game classes
for c in y av t b; do
	python3 -I -c 'import sys,zipfile; open(sys.argv[2],"wb").write(zipfile.ZipFile(sys.argv[1]).read(sys.argv[3]))' \
		"$SRC_JAR" "$WORK/game/$c.class" "$c.class"
done
java -cp "$CP:$WORK/tool" PatchCod "$WORK/game" "$WORK/patched"
for c in y av t b; do REPL+=("$c.class=$WORK/patched/$c.class"); done

# 3. manifest, then write the smaller jar
python3 "$HERE/build/manifest.py" "$SRC_JAR" "$WORK/MANIFEST.MF"
REPL+=("META-INF/MANIFEST.MF=$WORK/MANIFEST.MF")
JAR="$OUT/CallOfDuty_BT_Touch.jar"
PYTHONPATH="$TOOLS/py" python3 "$HERE/build/shrink.py" "$SRC_JAR" "$JAR" "${REPL[@]}" -Thumbs.db

# 4. check: everything else has the same bytes or the same pixels
java -cp "$WORK/tool" Verify "$SRC_JAR" "$JAR" y.class av.class t.class b.class META-INF/MANIFEST.MF -Thumbs.db
ls -l "$SRC_JAR" "$JAR"
