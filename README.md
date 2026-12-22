# Minecraft Puzzle

Minecraft Puzzle 是一个从零实现的 Minecraft 1.21.1 模组加载器。目标是在同一个实例里直接跑 Fabric、NeoForge、Forge 模组和自有 PulMod 格式，不改模组文件。

仓库：<https://github.com/SodiumMC/Minecraft-Puzzle>
许可：Apache-2.0（Copyright (C) 2026 OMS Work!）
状态：未完成（WIP）/ 实验性

> 项目还在开发中，当前只是 0.1.0 开发快照。功能不完整，真实整合包仍有已知失败项，请不要拿它日常游玩。详细限制见 [发布说明](docs/RELEASE.md) 和 [兼容性报告](docs/COMPATIBILITY.md)。

## 目前做到哪了

- **Fabric 模组**：已接入 intermediary 到 Mojmap 的运行时重映射、Access Widener / ClassTweaker（含 Quilt `access_widener`）、`preLaunch`、自定义入口点、`LanguageAdapter`、Mixin 与 MixinExtras。
- **扩展与加载界面**：支持模组通过 `AsmTransformer` 服务接口或 NeoForge/Forge `ICoreMod` 注册字节码转换器，客户端桌面启动带早期加载界面（`-Dpuzzle.earlyScreen=false` 可关闭）。
- **NeoForge 模组**：事件总线、DeferredRegister、注册事件、配置、网络和 Capability 等最小 shim 已可用，但还缺不少 API。
- **Forge 模组**：Forge 长尾块（W2-2 / W2-13b / W2-15 / W3-3 / W2-16）已通过 PR #17 合入主线（`094d312`）：在 `mods.toml`、`@Mod`、每模组事件总线、`DeferredRegister` / `RegisterEvent`、FML 生命周期与服务端事件之上，补齐 `SimpleChannel` payload handler 协议、`Capability` / 附件 NBT、`IEnergyStorage`、`FluidUtil` 容器子集、`ItemStackHandler` NBT 快照、`ConfigSyncService` socket 自测、Architectury 13.x starter 与 Bookshelf 21.1.60 service/registry/ingredient 形状；Tier B 23 个真实 Forge 样本专用服务端矩阵 `entered_world` 23/23（success 17 / skipped 6 / failed 0）。完整 Forge API、真实玩家进服交互与真实 MC Netty 仍未完成，见 [FORGE_COMPAT.md](docs/FORGE_COMPAT.md) §7。
- **PulMod**：自有模组格式，后缀 `.PulMod`，元数据放在 `META-INF/puzzle.mod.json`。
- **客户端与服务端**：服务端启动和单机进世界已经跑通，也支持 `-Dpuzzle.offscreen=true` 离屏验证。真实整合包里仍有一部分模组事件、渲染和 Mixin 兼容问题。
- **开发工具**：PDT 已用 Go 重写（源码在 `tools/pdt-go/`），提供 `issues`、`audit`、`missing`、`matrix`、`doctor`、`package` 等子命令；内核门禁和参考检查脚本也在 `tools/` 下。
- **最近更新（2026-12-20 晚）**：`puzzle.ps1` 支持裸 `--` 分隔游戏参数；运行时与构建优先尊重 `JAVA_HOME` / `PUZZLE_JAVA_HOME`，否则优先主版本恰为 21 的 JDK；真实 Fabric API（`fabric-api-0.116.12+1.21.1.jar`）可与 Puzzle 自带 shim 共存，补上 Registry / 生命周期事件桥接与类加载顺序；兼容层注入 `ChunkHolder.currentlyLoading`，供 Lithium 等模组使用。
- **最近一轮完整回归（2026-12-20，`longtail/forge` 合并 `upstream/main` @ `266b771` 后、并入主线前）**：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` **1011 checks / 0 failed**；conformance **9/9 PASS**（含 `probe-eventbridge`）；`./pdt issues --fail-on P0` EXIT 0；`./pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）；Tier B round12 最终矩阵见 [FORGE_COMPAT.md](docs/FORGE_COMPAT.md) §7.6。抽样矩阵读取日志里的 `[Puzzle] mod-summary` 作为真实 initialized / failed 数，不把发现的模组数量当成加载成功。

## 已知限制

- 只验证了 Minecraft 1.21.1 + JDK 21+，其他版本和环境没有支持。
- 真实整合包里仍会出现模组初始化失败、事件监听失败和订阅失败；Mixin 集成基于上游 Mixin 0.8.7 + MixinExtras，自研 native 注入器仅作备用路线，部分模组的 mixin 仍可能没有命中或只生效一部分。
- Forge 兼容层还不完整；多人游戏连接也未全部完成：Fabric / NeoForge payload 真连接收发与版本表达式已接（上游 PR #15），Forge `SimpleChannel` 已有 `ForgePayloadBridge` 入站第三路与配置阶段握手挂点，但真实 MC Netty 完整管线、收件人路由与登录阶段握手仍未完整验证；当前矩阵主要验证专用服务端与 `reference_check.py` 场景。
- 版本依赖冲突、完整配置系统、长时间稳定性测试等还没做。
- 模组文件全程只读（SHA-256 校验），仓库不打包、不分发 Minecraft、模组或测试数据。

## 快速开始

```bash
python3 tools/fetch_libs.py   # 下载第三方依赖，libs/*.jar 不提交仓库
./build.sh
./pdt doctor                  # 检查 JDK、游戏目录、依赖和运行环境
```

仓库不包含游戏本体。首次构建需要一份去混淆后的 1.21.1 游戏 jar，或者指向本机启动器的 meta 目录：

```bash
PUZZLE_META=/path/to/launcher/meta ./build.sh
```

启动服务端。如果 meta 目录下没有默认的 `versions/1.21.1/1.21.1.json`，用 `--version-json` 指定实际版本文件：

```bash
PUZZLE_META=/path/to/launcher/meta \
./puzzle --game-dir run-test --mods run-test/mods --accept-eula \
  --version-json /path/to/versions/1.21.1/1.21.1.json -- --nogui
```

启动客户端：

```bash
./puzzle --target client --game-dir run-client \
  --version-json /path/to/versions/1.21.1/1.21.1.json -- --username Dev

# 不弹窗口，适合自动验证
./puzzle --target client --game-dir run-client --jvm-args "-Dpuzzle.offscreen=true" \
  --version-json /path/to/versions/1.21.1/1.21.1.json -- --username Dev
```

其他常用参数：

```bash
./puzzle --jvm-args "-Xmx4G" ...              # 给游戏 JVM 传参数
PUZZLE_META=/path/to/meta ./puzzle ...        # 指定启动器 meta 目录
```

### 跨平台（Windows / macOS / Linux）

macOS / Linux 继续使用 `.sh` 脚本（`build.sh`、`puzzle`、`check.sh`、`pdt` 等），依赖 `tools/shell/portable.sh`。Windows 上可以直接在 PowerShell 运行同名的 `.ps1` 版本，不需要 Git Bash / MSYS2，功能与 `.sh` 版一致：

```powershell
.\build.ps1
.\pdt.ps1 doctor
.\puzzle.ps1 --target client --game-dir run-client --version-json <path> -- --username Dev
.\check.ps1
```

> `puzzle.ps1` 会把首个不属于启动器的参数自动交给游戏 JVM，裸 `--` 也能用；如果游戏参数与启动器选项重名（如 `--username`），用 `'--'` 明确分隔。

`tools/kernel_gate.ps1`、`tools/conformance.ps1`、`tools/tier_a_gate.ps1`、`tools/linkage_audit.ps1`、`tools/network_transport_check.ps1`、`tools/localize_workspace.ps1`、`tools/conformance/network-probe.ps1` 也都有对应的 `.ps1` 入口。Windows 下仍可用 Git Bash 运行原 `.sh` 脚本；macOS / Linux 不需要安装 PowerShell。

| 环境变量 | 作用 |
|---|---|
| `JAVA_HOME` / `PUZZLE_JAVA_HOME` | 显式指定 JDK；满足版本要求时优先使用，未指定时构建和启动默认优先 JDK 21 |
| `PUZZLE_JDK_ROOTS` | 额外的 JDK 扫描目录；Windows 的 `.ps1` 用 `;` 分隔，`.sh` 用 `:` 分隔 |
| `PUZZLE_META` | 启动器 meta 目录；默认会按平台查找 Modrinth App 的 `meta` |
| `PUZZLE_VERSION_JSON` | 构建和回归脚本使用的版本 json；`./puzzle` 自身用 `--version-json` 指定 |
| `PUZZLE_GAME_DIR` | 构建时查找 `.puzzle/libraries` 和 `.puzzle/game` 的测试游戏目录，默认 `run-test` |
| `PUZZLE_PYTHON` | 指定 Python 3，`check.sh` 和部分 `tools/*.py` 需要 |

## 模组格式

Minecraft Puzzle 的原生模组格式叫 PulMod，归档后缀是 `.PulMod`（仍兼容 `.jar`），内部元数据文件为 `META-INF/puzzle.mod.json`：

```json
{
  "id": "demo",
  "version": "1.0.0",
  "name": "Puzzle Demo",
  "entrypoints": { "main": ["dev.puzzle.demo.DemoMod"] },
  "depends": { "puzzle": ">=0.1.0" }
}
```

Fabric 和 NeoForge 模组可以直接放进 `mods/`。Forge 模组已能跑通 `mods.toml` / `@Mod` / 事件总线 / 注册 / 配置与一批真实模组（最终专用服务端样本矩阵 23/23 进世界），但依赖完整 Forge API、客户端渲染或真实玩家进服交互的模组仍会碰到缺口。

## 架构

启动分两段：`Launch` 负责解析游戏安装、去混淆并启动子进程，`Bootstrap` 负责类加载、模组加载和生命周期。各个模组先由 `ModAdapter`（Native / Fabric / NeoForge / Forge）翻译成统一的 `ModDescriptor`，再交给内核调度。更详细的内容见 [架构说明](docs/ARCHITECTURE.md)。

## 文档

- [交接文档](docs/HANDOVER.md)：开发状态、环境、调试方式和未决问题
- [架构说明](docs/ARCHITECTURE.md)
- [验收与实测](docs/ACCEPTANCE.md)
- [兼容性报告](docs/COMPATIBILITY.md)
- [发布说明](docs/RELEASE.md)
- [开发工具 PDT](docs/PDT.md) / [自动化验证 Reference Image](docs/REFERENCE.md)
- [进度记录](docs/PROGRESS.md) / [模组矩阵](docs/MATRIX.md)
- [Forge 兼容说明](docs/FORGE_COMPAT.md) / [加载器机制对照](docs/LOADER_FEATURES.md) / [长尾兼容方案](docs/LONGTAIL_PLAN.md)
- [Forge 长尾证据](docs/longtail/) / [Forge W0 基线与收尾](docs/LONGTAIL_FORGE_W0.md) / [非 Forge 隔离清单](docs/LONGTAIL_NONFORGE_ISOLATION.md)

## 贡献者

贡献者名单与贡献、版权声明见 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

## 许可

Copyright (C) 2026 OMS Work!

Minecraft Puzzle 采用 Apache License 2.0：

- 许可文本见 [LICENSE](LICENSE)，允许自由使用、修改、分发和商业使用。
- 第三方依赖遵循各自许可，见 [NOTICE.md](NOTICE.md)。
- 2026-12-19 之前发布的旧版本（包括 `v0.1.0`）仍按当时的 AGPL-3.0-or-later + 商业许可分发，说明见 [COMMERCIAL.md](COMMERCIAL.md)。
- 项目与 Mojang / Microsoft 没有关联，使用前需要自备正版 Minecraft 1.21.1。
