#!/usr/bin/env bash
# Builds patched copies of the PES 2012 J2ME jar:
#   - new Bluetooth code (src/BtNet.java) in place of class f
#   - frame time changed for 25 FPS and 30 FPS versions
#
# Usage: ./build.sh <original.jar> [out-dir]
# Needs: JDK 11+, python3, curl (downloads ASM from Maven Central once).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SRC_JAR="$(realpath "$1")"
OUT="$(realpath -m "${2:-$HERE/out}")"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

TOOLS="$HERE/.tools"
mkdir -p "$TOOLS" "$OUT"
ASM_VER=9.7
for a in asm asm-tree asm-commons; do
	for try in 1 2 3 4 5; do
		[ -f "$TOOLS/$a.jar" ] && break
		curl -sSfL -o "$TOOLS/$a.jar.part" \
			"https://repo1.maven.org/maven2/org/ow2/asm/$a/$ASM_VER/$a-$ASM_VER.jar" \
			&& mv "$TOOLS/$a.jar.part" "$TOOLS/$a.jar" || sleep 2
	done
	[ -f "$TOOLS/$a.jar" ] || { echo "could not download $a"; exit 1; }
done
CP="$TOOLS/asm.jar:$TOOLS/asm-tree.jar:$TOOLS/asm-commons.jar"

# 1. compile the new Bluetooth code against the JSR-82 stubs
mkdir -p "$WORK/classes" "$WORK/remap" "$WORK/tool"
javac --release 8 -XDstringConcat=inline -nowarn -implicit:none \
	-sourcepath "$HERE/stubs" -d "$WORK/classes" "$HERE"/src/*.java

# 2. rename to the game's names, write as 45.3 class files
javac -cp "$CP" -d "$WORK/tool" "$HERE/build/Remap.java"
java -cp "$CP:$WORK/tool" Remap "$WORK/classes" "$WORK/remap"

# 3. one jar per frame rate
for fps in 25 30; do
	case $fps in 25) ms=40 ;; 30) ms=33 ;; esac
	D="$WORK/jar$fps"
	mkdir -p "$D"
	(cd "$D" && unzip -q "$SRC_JAR")
	cp "$WORK/remap/f.class" "$WORK/remap/BtWatch.class" "$D/"
	python3 "$HERE/build/patch_fps.py" "$D/b.class" "$ms"
	python3 "$HERE/build/pack.py" "$D" "$OUT/PES2012_BT_${fps}fps.jar"
done
ls -l "$OUT"
