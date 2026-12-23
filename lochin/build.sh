#!/usr/bin/env bash
# Builds out/TungiLochin.jar from source. Pictures are in res/, sounds are made by code.
# Needs: JDK 11+, curl (downloads the CLDC/MIDP API, ASM and ProGuard once).
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
T="$HERE/.tools"
OUT="$HERE/out"
W="$(mktemp -d)"
trap 'rm -rf "$W"' EXIT
mkdir -p "$T" "$OUT" "$W/boot" "$W/c8" "$W/tool"
get() {
	for i in 1 2 3 4 5 6; do
		[ -f "$T/$2" ] && return
		curl -sSfL -o "$T/$2.part" "https://repo1.maven.org/maven2/$1" && mv "$T/$2.part" "$T/$2" || sleep 1
	done
	[ -f "$T/$2" ] || { echo "could not download $2"; exit 1; }
}
get org/microemu/cldcapi11/2.0.4/cldcapi11-2.0.4.jar cldc.jar
get org/microemu/midpapi20/2.0.4/midpapi20-2.0.4.jar midp.jar
get net/sf/proguard/proguard-base/6.2.2/proguard-base-6.2.2.jar proguard.jar
get org/ow2/asm/asm/9.7/asm-9.7.jar asm.jar
get org/ow2/asm/asm-commons/9.7/asm-commons-9.7.jar asm-commons.jar
get org/ow2/asm/asm-tree/9.7/asm-tree-9.7.jar asm-tree.jar
JC="javac -nowarn -source 8 -target 8"
$JC -bootclasspath "$T/cldc.jar" -d "$W/boot" "$HERE/build/boot/java/lang/StringBuilder.java"
$JC -bootclasspath "$W/boot:$T/cldc.jar:$T/midp.jar" -d "$W/c8" "$HERE"/src/*.java
CP="$T/asm.jar:$T/asm-commons.jar:$T/asm-tree.jar"
javac -nowarn -cp "$CP" -d "$W/tool" "$HERE/build/Build.java"
java -Djava.awt.headless=true -cp "$CP:$W/tool" Build "$W/c8" "$W/c3"
cp "$HERE"/res/* "$W/c3/"
(cd "$W/c3" && jar cfM "$W/raw.jar" .)
java -cp "$T/proguard.jar" proguard.ProGuard -injars "$W/raw.jar" -outjars "$W/pre.jar" \
	-libraryjars "$T/cldc.jar" -libraryjars "$T/midp.jar" "@$HERE/build/game.pro" > "$W/pg.log" 2>&1 || { cat "$W/pg.log"; exit 1; }
cat > "$W/MANIFEST.MF" <<'M'
MIDlet-Name: Tungi Lochin
MIDlet-Version: 2.0.0
MIDlet-Vendor: Tungi Lochin
MIDlet-Icon: /icon.png
MIDlet-1: Tungi Lochin, /icon.png, LochinMIDlet
MIDlet-Touch-Support: true
Nokia-MIDlet-App-Orientation: landscape
Nokia-UI-Enhancement: EnableMultiPointTouchEvents
MicroEdition-Configuration: CLDC-1.1
MicroEdition-Profile: MIDP-2.0
M
rm -f "$OUT/TungiLochin.jar"
mkdir "$W/fin" && (cd "$W/fin" && unzip -q "$W/pre.jar" && rm -rf META-INF && jar cfm "$OUT/TungiLochin.jar" "$W/MANIFEST.MF" .)
ls -l "$OUT/TungiLochin.jar"
