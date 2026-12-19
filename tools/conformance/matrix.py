# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
#
# Commercial license: see COMMERCIAL.md.
# WIP / experimental: this project is incomplete; do not use for daily play.
"""Tier B regression matrix: local real-mod manifest and per-mod boot helper."""
from __future__ import annotations

import shutil
import subprocess
import time
from pathlib import Path

# §8.3 target list: 8 real 1.21.1 mods attempted from Modrinth when the network is reachable.
TIER_B_TARGETS = [
    {"slug": "jei", "name": "Just Enough Items", "contract": "客户端物品列表/配方查看桥接"},
    {"slug": "create", "name": "Create", "contract": "Create 自定义注册表/机制链路"},
    {"slug": "architectury-api", "name": "Architectury API", "contract": "跨加载器 API 抽象层"},
    {"slug": "curios", "name": "Curios API", "contract": "饰品能力槽位挂载"},
    {"slug": "jade", "name": "Jade", "contract": "Waila 式高亮信息提供者"},
    {"slug": "appleskin", "name": "AppleSkin", "contract": "饥饿/饱和度显示联动"},
    {"slug": "patchouli", "name": "Patchouli", "contract": "书典数据包加载"},
    {"slug": "farmers-delight", "name": "Farmer's Delight", "contract": "农耕扩展内容注册"},
]

# Known demo mods in run-test/mods (not counted as real regression targets).
DEMO_NAMES = {"fabdemo.jar", "forgedemo.jar", "neodemo.jar", "demo.PulMod", "mixindemo.PulMod"}

# Local real Forge mods already vendored under run-test/mods (read-only).
LOCAL_TARGETS = [
    {"file": "1.21.1-macrokeybinds-1.3.1.jar", "name": "Macro Keybinds", "contract": "按键宏绑定注册与按键事件"},
    {"file": "Boxlib-forge-14.4.2.jar", "name": "Boxlib", "contract": "Box 系列基础库/能力注册"},
    {"file": "Controlling-forge-1.21.1-19.0.7.jar", "name": "Controlling", "contract": "按键控制列表检索桥接"},
    {"file": "CoordinatesDisplay-forge-13.2.0.jar", "name": "Coordinates Display", "contract": "坐标显示 HUD 客户端挂载"},
    {"file": "DayCount-1.6.2-Forge-mc1.21.jar", "name": "DayCount", "contract": "天数计数生命周期订阅"},
    {"file": "guiscalekeys-forge-1.21.1-1.0.0.1.jar", "name": "GuiScaleKeys", "contract": "按键设置界面挂载"},
    {"file": "MouseTweaks-forge-mc1.21-2.26.jar", "name": "MouseTweaks", "contract": "鼠标交互 mixin 钩子"},
    {"file": "NoChatReports-FORGE-1.21.1-v2.9.1.jar", "name": "NoChatReports", "contract": "聊天签名关闭链路"},
    {"file": "tagtooltips-forge-1.21.1-1.2.0.jar", "name": "TagTooltips", "contract": "物品标签 tooltip 挂载"},
]


def list_local_entries(root: Path) -> list[dict]:
    """Enumerate vendored real mods + demos under run-test/mods (read-only)."""
    mods_dir = root / "run-test" / "mods"
    known = {t["file"]: t for t in LOCAL_TARGETS}
    entries: list[dict] = []
    if not mods_dir.is_dir():
        return entries
    for jar in sorted(mods_dir.iterdir()):
        if jar.suffix.lower() not in (".jar", ".pulmod"):
            continue
        demo = jar.name in DEMO_NAMES
        target = known.get(jar.name, {})
        entries.append({
            "file": jar.name,
            "path": str(jar.relative_to(root)),
            "name": target.get("name", jar.stem),
            "contract": target.get("contract", "本地真实模组回归"),
            "source": "local",
            "demo": demo,
        })
    return entries


def boot_command(root: Path, entry: dict, game_dir: Path, mods_dir: Path, port: int) -> list[str]:
    return [
        str(root / "puzzle"), "--game-dir", str(game_dir), "--mods", str(mods_dir),
        "--accept-eula", "--", "--nogui", "--port", str(port),
    ]


def boot_one(root: Path, entry: dict, game_dir: Path, mods_dir: Path, port: int,
             timeout: int, log_path: Path) -> dict:
    """Boot a single mod in an isolated game dir; record Done( / crash / timeout."""
    if mods_dir.exists():
        shutil.rmtree(mods_dir)
    mods_dir.mkdir(parents=True, exist_ok=True)
    source = root / entry["path"]
    shutil.copy2(source, mods_dir / source.name)

    cmd = boot_command(root, entry, game_dir, mods_dir, port)
    start = time.time()
    with open(log_path, "w", encoding="utf-8") as out:
        proc = subprocess.Popen(cmd, cwd=str(root), stdout=out, stderr=subprocess.STDOUT)
    ok = False
    deadline = time.time() + timeout
    while time.time() < deadline:
        text = log_path.read_text(errors="ignore") if log_path.exists() else ""
        if "Done (" in text:
            ok = True
            break
        if proc.poll() is not None:
            break
        time.sleep(1)
    if proc.poll() is None:
        proc.terminate()
        try:
            proc.wait(timeout=15)
        except Exception:  # noqa: BLE001
            proc.kill()
    text = log_path.read_text(errors="ignore") if log_path.exists() else ""
    reason = "ok" if ok else ("crashed" if proc.returncode not in (0, None) else "timeout")
    if not ok:
        for line in text.splitlines():
            if "Exception" in line or "Error" in line or "failed" in line:
                reason = line.strip()[:160]
                break
    return {
        "mod": entry["file"],
        "ok": ok,
        "seconds": round(time.time() - start, 1),
        "reason": reason,
        "log": str(log_path.relative_to(root)),
    }
