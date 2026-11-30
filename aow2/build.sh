#!/usr/bin/env bash
# Builds an optimized copy of Art of War 2 Online (J2ME):
#   - menus/lobby/map at 20 FPS instead of 10 (battle speed unchanged)
#   - no busy-wait while waiting for the screen (less CPU, less heat)
#   - smaller jar: lossless PNG re-encoding and zopfli compression
#
# Usage: ./build.sh <original.jar> [out-dir]
# Needs: JDK 11+, python3, curl and pip (downloads ASM and zopfli once).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SRC_JAR="$(realpath "$1")"
OUT="$(realpath -m "${2:-$HERE/out}")"
MENU_MS=50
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

# 1. patch the game canvas (class e)
mkdir -p "$WORK/tool"
javac -nowarn -cp "$CP" -d "$WORK/tool" "$HERE/build/PatchAow.java" "$HERE/build/Verify.java"
python3 -I -c 'import sys,zipfile; open(sys.argv[2],"wb").write(zipfile.ZipFile(sys.argv[1]).read("e.class"))' \
	"$SRC_JAR" "$WORK/e.class"
java -cp "$CP:$WORK/tool" PatchAow "$WORK/e.class" "$WORK/e2.class" "$MENU_MS"

# 2. write the smaller jar with the patched class
NAME="$(basename "$SRC_JAR" .jar)"
PYTHONPATH="$TOOLS/py" python3 "$HERE/build/shrink.py" "$SRC_JAR" "$OUT/${NAME}_opt.jar" "e.class=$WORK/e2.class"

# 3. check: same entries, same bytes or same pixels everywhere else
java -cp "$WORK/tool" Verify "$SRC_JAR" "$OUT/${NAME}_opt.jar" e.class
ls -l "$SRC_JAR" "$OUT/${NAME}_opt.jar"
