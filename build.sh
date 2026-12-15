#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md).
# WIP / incomplete: do not use for daily play.
# Builds the loader and the demo mod. Offline: only the vendored libs/ jars are needed.
set -euo pipefail
cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home}"
JAVAC="$JAVA_HOME/bin/javac"
JAR="$JAVA_HOME/bin/jar"

rm -rf build
mkdir -p build/classes build/demo-classes run-test/mods

CP="$(printf '%s:' libs/*.jar)"
META_HOME="${PUZZLE_META:-$HOME/Library/Application Support/ModrinthApp/meta}"
if [ -d "$META_HOME/libraries" ]; then
  MCLIBS="$(find "$META_HOME/libraries" -name '*.jar' | tr '\n' ':')"
else
  MCLIBS=""
fi
find src/main/java -name '*.java' > build/sources.txt
"$JAVAC" --release 21 -proc:none -encoding UTF-8 -cp "$CP" -d build/classes @build/sources.txt
# Fabric API shims need Minecraft classes, so they are compiled separately once a deobf jar exists.
GAME_JAR_FOR_SHIMS=""
# Prefer the launcher metadata cache, then Puzzle's own deobf jars (never another loader's dir).
for candidate in \
    "$META_HOME/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "matrix/packs/mixed/game/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "matrix/packs/fabric/game/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar"; do
  if [ -f "$candidate" ]; then
    GAME_JAR_FOR_SHIMS="$candidate"
    break
  fi
done
if [ -z "$GAME_JAR_FOR_SHIMS" ]; then
  echo "warning: no deobfuscated game jar found; building core only (Fabric/NeoForge shims skipped)." >&2
  echo "         run the server or client once (./puzzle --game-dir run-test --accept-eula -- --nogui)" >&2
  echo "         to create \$PUZZLE_META/.puzzle/game/minecraft-1.21.1-mojmap.jar, then rebuild." >&2
fi
if [ -f "$GAME_JAR_FOR_SHIMS" ]; then
  mkdir -p build/fabric-api-classes
  find fabric-api-shim/src neoforge-shim/src -name '*.java' > build/fabric-api-sources.txt
  "$JAVAC" --release 21 -proc:none -encoding UTF-8 \
    -cp "build/classes:$CP:$GAME_JAR_FOR_SHIMS:$MCLIBS" -d build/fabric-api-classes @build/fabric-api-sources.txt
  cp -R build/fabric-api-classes/. build/classes/
  if [ -d plus-shim/src ]; then
    mkdir -p build/plus-shim-classes
    find plus-shim/src -name '*.java' > build/plus-shim-sources.txt
    if [ -s build/plus-shim-sources.txt ]; then
      "$JAVAC" --release 21 -proc:none -encoding UTF-8 \
        -cp "build/classes:$CP:$GAME_JAR_FOR_SHIMS:$MCLIBS" -d build/plus-shim-classes @build/plus-shim-sources.txt
      (cd build/plus-shim-classes && "$JAR" --create --file ../plus-shim.jar .)
    fi
  fi
else
  echo "warning: skipping Fabric API shims ($GAME_JAR_FOR_SHIMS not found; run the server once)"
fi

cp -R src/main/resources/. build/classes/
"$JAR" --create --file build/puzzle.jar.new -C build/classes .
mv -f build/puzzle.jar.new build/puzzle.jar
echo "built build/puzzle.jar"
cp build/puzzle.jar puzzle.jar.new && mv -f puzzle.jar.new puzzle.jar
if [ -f build/plus-shim.jar ]; then
  cp build/plus-shim.jar plus-shim.jar.new && mv -f plus-shim.jar.new plus-shim.jar
fi

find demo-mod/src -name '*.java' > build/demo-sources.txt
"$JAVAC" --release 21 -proc:none -encoding UTF-8 -cp "build/puzzle.jar" -d build/demo-classes @build/demo-sources.txt
mkdir -p build/demo-classes/META-INF
cat > build/demo-classes/META-INF/puzzle.mod.json <<'JSON'
{
  "id": "demo",
  "version": "1.0.0",
  "name": "Puzzle Demo",
  "entrypoints": { "main": ["dev.puzzle.demo.DemoMod"] },
  "depends": { "puzzle": ">=0.1.0" }
}
JSON
rm -f run-test/mods/demo.jar
"$JAR" --create --file run-test/mods/demo.PulMod -C build/demo-classes .
echo "built run-test/mods/demo.PulMod"

# Mixin demo needs the deobfuscated game jar to compile against.
GAME_JAR="$GAME_JAR_FOR_SHIMS"
if [ -f "$GAME_JAR" ]; then
  mkdir -p build/mixin-classes
  find demo-mixin/src -name '*.java' > build/mixin-sources.txt
  "$JAVAC" --release 21 -proc:none -encoding UTF-8 \
    -cp "build/puzzle.jar:$CP:$GAME_JAR" -d build/mixin-classes @build/mixin-sources.txt
  cp -R demo-mixin/resources/. build/mixin-classes/
  rm -f run-test/mods/mixindemo.jar
  "$JAR" --create --file run-test/mods/mixindemo.PulMod -C build/mixin-classes .
  echo "built run-test/mods/mixindemo.PulMod"
else
  echo "skipping mixin demo (run the server once to create $GAME_JAR)"
fi

# Fabric-format demo mod: uses loader + lifecycle API shims.
if [ -f "$GAME_JAR" ]; then
  mkdir -p build/fabric-demo-classes
  find fabric-demo/src -name '*.java' > build/fabric-demo-sources.txt
  "$JAVAC" --release 21 -proc:none -encoding UTF-8 \
    -cp "build/classes:$CP:$GAME_JAR:$MCLIBS" -d build/fabric-demo-classes @build/fabric-demo-sources.txt
  cp -R fabric-demo/resources/. build/fabric-demo-classes/
  "$JAR" --create --file run-test/mods/fabdemo.jar -C build/fabric-demo-classes .
  echo "built run-test/mods/fabdemo.jar"
else
  echo "skipping Fabric demo mod"
fi

# NeoForge-format demo mod (registry + event).
if [ -f "$GAME_JAR" ]; then
  mkdir -p build/neoforge-demo-classes
  find neoforge-demo/src -name '*.java' > build/neoforge-demo-sources.txt
  "$JAVAC" --release 21 -proc:none -encoding UTF-8 \
    -cp "build/classes:$CP:$GAME_JAR:$MCLIBS" -d build/neoforge-demo-classes @build/neoforge-demo-sources.txt
  cp -R neoforge-demo/resources/. build/neoforge-demo-classes/
  "$JAR" --create --file run-test/mods/neodemo.jar -C build/neoforge-demo-classes .
  echo "built run-test/mods/neodemo.jar"
else
  echo "skipping NeoForge demo mod"
fi
