#!/usr/bin/env bash
# Stage E server smoke: 6 mods + BoxLib + probe-capability. Timeout 45, expected exit 124.
set -uo pipefail
export JAVA_HOME="/d/forge/runtime/jdk-21.0.9+10"
export PUZZLE_JAVA_HOME="$JAVA_HOME"
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
unset _JAVA_OPTIONS
cd "$(dirname "$0")" || exit 9
OUT="server_e_capability.log"
timeout 45 ./puzzle --target server --game-dir run-test --mods run-test/mods-probe \
  --version-json "$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json" \
  --libraries-dir "$PUZZLE_META/libraries" > "$OUT" 2>&1
echo "SERVER_EXIT=$?"
echo "ERROR_COUNT=$(grep -c 'ERROR' "$OUT")"
echo "--- Done / lifecycle / probe lines ---"
grep -n -E "Done \(|probe-capability|fired forge lifecycle" "$OUT" | head -30
