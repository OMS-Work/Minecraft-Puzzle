# SCL（Sky Craft Launcher）接入

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Minecraft Puzzle 作为 SCL 的加载器选项（Beta）接入。SCL 负责账户、版本/资源/库管理；
Minecraft Puzzle 负责游戏 JVM 构建、去混淆与模组加载。

## 契约

SCL 调用：

```bash
python3 <Puzzle>/tools/scl_launch.py \
  --root <SCL 根目录（versions/libraries/assets）> \
  --instance <实例目录（mods/saves/logs）> \
  --version-id 1.21.1 \
  --username <玩家名> [--uuid <uuid>] [--token <token>] \
  [--java <java 可执行文件>]
```

- `--root` 下的版本布局：`versions/<id>/<id>.json` + `versions/<id>/<id>.jar`；
  原版库在 `libraries/`，资源在 `assets/`。
- 实例目录会被用作游戏目录（`--game-dir`），`<instance>/mods` 为模组目录。
- 脚本选择 JDK（`--java` > `PUZZLE_JAVA_HOME`/`JAVA_HOME` > 已安装的最高 JDK ≥ 21），
  透传游戏日志到 stdout，退出码即游戏退出码。
- 首次启动时 Minecraft Puzzle 会在 `<instance>/.puzzle` 生成去混淆缓存与映射。

## Minecraft Puzzle 侧改动

- `dev.puzzle.launch.Launch` 新增外部启动器布局参数：
  `--version-json`、`--client-jar`、`--libraries-dir`、`--assets-dir`
  （不传时仍按 Modrinth App meta 布局解析）。
- `tools/scl_launch.py` 为 SCL 提供稳定 CLI；`--dry-run` 输出完整的 java 命令行，便于调试。

## 验证

```bash
python3 tools/scl_launch.py --root "$HOME/Library/Application Support/minecraft" \
  --instance /tmp/puzzle-scl-test --version-id 1.21.1 --username Test --dry-run
```

SCL 侧接入点：`src/renderer/src/App.tsx`（加载器选择弹窗）、`src/main/index.ts`（IPC）、
`src/main/core/installer.ts` / `launcher.ts`（安装与启动）。


## SCL 侧实际接入（MVP）

- 加载器选项：`1.21.1` 的“安装此版本 → 加载器”弹窗中新增 **Minecraft Puzzle（Beta）**，
  仅当目标版本为 `1.21.1` 时可用。
- 版本 id：`1.21.1-puzzle`；版本目录写入 `scl-loader.json`：
  `{ "loader": "puzzle", "gameVersion": "1.21.1", "versionId": "1.21.1-puzzle" }`。
- IPC：`puzzle:install`（preload `window.scl.installPuzzle(mc)`）；启动复用 `launch:start`。
- 启动参数：SCL 传 `--root/--instance/--version-id/--username/--uuid/--token/--user-type/--java/
  --puzzle-home`，并把 `config.maxMemory/minMemory`、`config.jvmArgs` 转成 `--jvm-arg`。
- 账号：通过 `--username/--uuid/--access-token/--user-type` 传给 Minecraft Puzzle，由 `Launch` 统一
  替换版本 JSON 中的账号占位符（包装器不再直接拼这些游戏参数，避免 joptsimple 重复参数）。
- 停止游戏：SCL 对 wrapper 发 SIGTERM；`scl_launch.py` 转发给游戏 JVM，
  `Launch` 的 shutdown hook 再终止 stage-2 JVM。退出码 130/143 在 SCL 中视为用户停止，
  不再弹出崩溃窗口。
- `--prepare-only`：只做版本解析/去混淆/依赖检查，不启动游戏（供安装后校验）。


## 实例目录

Minecraft Puzzle 版本使用 SCL 的隔离实例布局：

```
versions/1.21.1-puzzle/
├── 1.21.1-puzzle.json
├── 1.21.1-puzzle.jar
├── scl-loader.json
└── game/                 # 传给 Puzzle 的 --instance（游戏目录）
    ├── mods/
    ├── config/
    ├── resourcepacks/
    ├── shaderpacks/
    ├── saves/
    ├── logs/
    ├── crash-reports/
    ├── datapacks/
    ├── defaultconfigs/
    ├── screenshots/
    └── server-resource-packs/
```

安装时创建；启动时也会补齐这些目录。
安装只创建空 `mods/`，不会复制或加载启动器根目录的模组。
