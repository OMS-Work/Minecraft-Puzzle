# Minecraft Puzzle

**一个从零实现的 Minecraft 1.21.1 模组加载器**，目标是在内核里原生承载三种生态（Fabric / Forge / NeoForge）
以及自己的模组格式，而不是"在别人的加载器上打补丁"。

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo/puzzle-logo-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/logo/puzzle-logo-light.png">
    <img src="docs/logo/puzzle-logo-light.png" alt="Minecraft Puzzle logo — Minecraft 1.21.1 mod loader" width="860">
  </picture>
</p>

仓库：<https://github.com/SodiumMC/Puzzle> · 许可：AGPL-3.0-or-later + 商业双许可（Copyright (C) 2026 OMS Work!）· 状态：**未完成（WIP）/ 实验性**

![license](https://img.shields.io/badge/license-AGPL--3.0--or--later%20%2B%20Commercial-blue) ![status](https://img.shields.io/badge/status-WIP%20%2F%20incomplete-red)

> ⚠️ **未完成（Work in Progress）/ 实验性项目 —— 请勿用于日常游玩。**
> Minecraft Puzzle 目前只是早期原型：能加载一部分模组、能进入游戏并完成少量真实操作，但仍有大量已知失败与未实现功能。
> 这份 README 里的任何"通过"都只是当前开发快照，不代表 Minecraft Puzzle 已经做好。

> 版本 0.1.0（开发中）。服务端与客户端都在真实 1.21.1 上做过冒烟验证：Fabric / NeoForge 模组可加载、注册、
> 收发 payload，部分模组内容可渲染与交互。Forge 仍是"识别 + 解释"。
> 它不是"什么 mod 都能跑"的成品——详见 [兼容性体检](docs/COMPATIBILITY.md) 与 [发布说明](docs/RELEASE.md)。

## 当前状态（2026-12-15，开发快照）

```
矩阵（Modrinth 抽样 361 模组混装）：服务端 361 loaded / 0 failed / booted；客户端 361 loaded / 0 failed / booted
RIR 参考镜像：11/11 PASS；`./pdt issues`：0
真机冒烟（真实整合包 197 模组，单机）：可进入世界 / 打开创造栏 / 取物 / 放置并渲染 Create 齿轮
  但：4 个模组初始化失败（balm、moonlight、mousetweaks、modernfix）、21 项事件监听失败、
  2 项事件订阅失败；退出时偶发探针 SIGSEGV
```

- **未完成**：矩阵只覆盖抽样模组，不能代表所有整合包；真实整合包仍有可见失败项，也没有做过长时间游玩验证。
- 模组文件全程未修改（`mod-integrity` 用 SHA-256 校验）；Minecraft Puzzle 不打包、不分发任何模组或游戏文件。
- JDK 21 为默认运行时；遇到高版本类会在日志打印 `JDK VERSION MISMATCH` 与修复方式。
- 安装、构建、验证与已知限制见 [发布说明](docs/RELEASE.md)；开发过程记录见 [docs/PROGRESS.md](docs/PROGRESS.md)、[docs/MATRIX.md](docs/MATRIX.md)。
- **开发者/接手者请先读 [docs/HANDOVER.md](docs/HANDOVER.md)**：当前进度、未决问题、调试开关、验证命令与踩坑清单。

## 支持开发（爱发电）

Minecraft Puzzle 是个人独立项目，调试、回归与打包的算力开销不小。如果它帮到了你，欢迎通过爱发电支持：

**https://ifdian.net/a/PuzzleMC**

- 档位：￥6/月「关注支持」、￥30/月「同行者」、￥100/月「共筑者」，以及自选金额（单次）。
- 赞助是**自愿支持，不是购买服务**：不包含 Minecraft 本体、资源或任何模组文件，Minecraft Puzzle 不打包、不分发模组。
- 赞助不改变开源许可（见下方「许可」），也不代表转让所有权。
- 赞助者名单与说明见 [docs/SPONSORS.md](docs/SPONSORS.md)；爱发电页面文案与素材见 [docs/afdian/PAGE.md](docs/afdian/PAGE.md)。
- Minecraft Puzzle 与 Mojang / Microsoft 无任何关联，需要自备正版 Minecraft 1.21.1。

## 开发工具（PDT）

`./pdt` 汇总开发流程：`pick`（抽选新模组）、`matrix`（加载矩阵）、`issues`（问题账本）、
`package`（发布包）、`audit`（代码体检）、`status`（汇总）。
RIR 是独立组件，用法见 [docs/REFERENCE.md](docs/REFERENCE.md)，不从 PDT 调用。
详见 [docs/PDT.md](docs/PDT.md)。

## 实测（真实 1.21.1，非模拟）

```
[Puzzle] auto-connecting to 127.0.0.1:25601
[Server] Puzzle[/127.0.0.1:52344] logged in with entity id 25
[Server] Puzzle joined the game
[FabDemo] sent payload to Puzzle
[FabDemo] received payload: hello from the server
```

- 服务端 `Done` 约 0.9–1.2 s（世界已存在时）；
- 客户端带 5 个模组进入主菜单，并能连接本地服务端；
- Fabric / NeoForge 的注册、生命周期事件、自定义 payload 收发都有真实运行日志。

完整证据与限制见 [docs/ACCEPTANCE.md](docs/ACCEPTANCE.md)。

## 三种生态的现状（诚实矩阵）

| 生态 | 识别 | 元数据 | 字节码重映射 | 入口点分发 | API 层 | 结论 |
|---|---|---|---|---|---|---|
| **Minecraft Puzzle 原生** | ✅ | ✅ | — | ✅ | ✅ | 完整可用 |
| **Fabric** | ✅ | ✅ | ✅ intermediary → Mojmap | ✅ | ✅ loader + lifecycle + registry + 网络收发 | AppleSkin 可完整初始化，payload 可收发 |
| **NeoForge** | ✅ | ✅ | 不需要（同为 Mojmap） | ✅（`@Mod` + 事件） | ✅ 事件总线 + DeferredRegister（物品真实注册） | 只做注册与事件的模组已可运行 |
| **Forge** | ✅ | 部分 | SRG / 补丁差异 | ❌ | ❌ | 识别并给出原因，不加载 |

为什么 NeoForge / Forge 停在"识别"：它们不是"格式问题"，而是**API 表面问题**。
NeoForge 模组的每一行 `net.neoforged.*` 调用都需要 Minecraft Puzzle 提供一个同语义的实现（事件总线、注册表、
数据组件、网络 payload），Forge 还额外叠加自己的补丁与 SRG 历史包袱。这是按模块推进的工程，
不是一次适配能解决的。**Minecraft Puzzle 的适配器层就是为这件事留的接口**：每个生态一个 `ModAdapter`，
互不污染，先做的先上。

## 架构

```
            ┌──────────────────────────── Puzzle core ────────────────────────────┐
            │  两阶段启动 · 类加载隔离 · 依赖排序 · 生命周期 · 事件总线 · 重映射引擎  │
            └───────────────▲──────────────▲───────────────▲──────────────▲──────┘
                            │              │               │              │
                    NativeAdapter   FabricAdapter   NeoForgeAdapter   ForgeAdapter
                  puzzle.mod.json   fabric.mod.json  neoforge.mods.toml  mods.toml
```

每个 `ModAdapter` 只做三件事：**认领 jar**（`matches`）、**翻译元数据**（`read` 返回统一的
`ModDescriptor`）、**准备 jar**（重映射/解包）。之后类加载、排序、生命周期全部由内核统一处理。

- **Fabric 适配器**：把 Fabric 的 intermediary 映射与 Mojang 映射复合成一份 tiny v2
  （`intermediary → named`），交给 tiny-remapper 做带继承修复的重映射，产物按内容哈希缓存。
- **NeoForge / Forge 适配器**：识别后抛出 `UnsupportedPlatformException`，由注册表记录成一条
  明确说明，而不是静默忽略或让游戏崩溃。

启动分两个进程：`Launch` 负责安装解析与去混淆（需要可靠的工作目录），`Bootstrap` 负责类加载与模组。
详见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 性能（都是实测，不是估算）

| 指标 | 数值 |
|---|---|
| 原版 jar 去混淆（8269 类，首次） | 约 4–8 秒，之后走缓存 |
| 模组发现 + Fabric 重映射（2 个模组） | 41 ms |
| 类索引（8314 个类名） | 包含在上面 |
| 从进入 `Bootstrap` 到调用游戏主类 | 113 ms |
| 服务端 `Done`（世界已存在） | 0.96 s |

已经做的优化：

- **并行适配**：多个模组的解析/重映射跑在固定线程池里（最多 4 线程），结果按磁盘顺序回收。
- **内容寻址缓存**：重映射产物以 `sha1(源 jar) + 映射指纹` 命名，命中即跳过；改了模组或换了映射自动失效。
- **单次目录探测**：`ZipFile.getEntry` 只读中央目录，不为识别元数据解压整个 jar。
- **精确类索引**：只把"游戏 + 模组 jar 里真实存在的类名"放进子优先集合，避免前缀误伤，也避免重复扫描。
- **失败隔离**：单个模组初始化抛异常只记录并继续，不阻断启动。

## 快速开始

需要 JDK 21，以及一个装好 1.21.1 的启动器目录（默认读 Modrinth App 的 `meta`）。

> 首次构建需要一份去混淆的 1.21.1 游戏 jar：Minecraft Puzzle 会优先读取
> `$PUZZLE_META/.puzzle/game/minecraft-1.21.1-mojmap.jar`；没有时请先启动一次服务端/客户端生成（见 `build.sh` 提示与 [docs/RELEASE.md](docs/RELEASE.md)）。
> 仓库**不包含**模组矩阵的测试数据（`matrix/`）、游戏本体或任何模组文件。

```bash
./build.sh
./puzzle --game-dir run-test --mods run-test/mods --accept-eula -- --nogui
```

### 跨平台（macOS / Linux / Windows）

`build.sh`、`puzzle`、`check.sh`、`pdt` 共用 `tools/shell/portable.sh`，三个平台的差异由它统一处理：
classpath 分隔符、POSIX ↔ 原生路径、`javac` 的 32KB 命令行上限（大 classpath 走 `@argfile`）、
JDK 自动探测，以及启动器 `libraries/` 里多版本共存时的按版本 json 精确取库。

Windows 上用 Git Bash（MSYS2 / Cygwin 亦可），不需要改脚本：

```bash
# PowerShell 里调用 Git 自带的 bash（路径按自己的仓库位置替换）
& 'C:\Program Files\Git\bin\bash.exe' -lc 'cd /d/dev/Project/SodiumMC/Puzzle && JAVA_HOME=/d/dev/Runtime/Lang/Java/Temurin/21 ./build.sh'
```

| 环境变量 | 作用 |
|---|---|
| `JAVA_HOME` / `PUZZLE_JAVA_HOME` | 指定 JDK 21+（构建优先用恰好 21，与作者环境一致） |
| `PUZZLE_JDK_ROOTS` | 额外的 JDK 扫描根目录，`:` 分隔（如 `/d/dev/Runtime/Lang/Java`） |
| `PUZZLE_META` | 启动器 meta 目录（默认按平台猜 Modrinth App 的 `meta`） |
| `PUZZLE_VERSION_JSON` | 明确指定版本 json；meta 下有多个版本时用它锁定 |
| `PUZZLE_GAME_DIR` | 读取 `<game-dir>/.puzzle/libraries` 里 Puzzle 自己下载的库，默认 `run-test` |
| `PUZZLE_PYTHON` | 指定 Python 3 解释器（`check.sh` / `pdt` 用） |

```bash
./puzzle --target client --game-dir run-client -- --username Dev   # 客户端（未验证）
./puzzle --jvm-args "-Xmx4G" ...                                   # 透传 JVM 参数
PUZZLE_META=/path/to/meta ./puzzle ...                           # 指定启动器元数据（变量名沿用旧名）
```

## 写一个 Minecraft Puzzle 原生模组

`META-INF/puzzle.mod.json`：

```json
{
  "id": "demo",
  "version": "1.0.0",
  "name": "Puzzle Demo",
  "entrypoints": { "main": ["dev.puzzle.demo.DemoMod"] },
  "depends": { "puzzle": ">=0.1.0" }
}
```

```java
public final class DemoMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Loader loader = Puzzle.getLoader();
        loader.log("hello from " + loader.mods().size() + " mod(s)");
        loader.events().register(GameStartingEvent.class,
                event -> loader.log("starting " + event.mainClass()));
    }
}
```

Fabric 模组不需要改任何东西——直接放进 `mods/`。

## 目录

```
src/main/java/dev/puzzle/
  launch/     Launch（阶段一）、MinecraftInstall、GameRemapper、ProguardToTiny、JarSanitizer
  boot/       Bootstrap（阶段二）、GameClassLoader、ModLoaderImpl
  adapter/    ModAdapter SPI、AdapterRegistry、nativeformat/、fabric/、neoforge/、forge/
  api/        ModInitializer、Loader、ModInfo、EventBus、Puzzle、GameStartingEvent
  shim/       FabricLoaderShim
src/main/java/net/fabricmc/   Fabric API 兼容 shim（ModInitializer、FabricLoader、Event…）
src/main/resources/assets/puzzle/intermediary-1.21.1-v2.tiny
fabric-api-shim/  neoforge-shim/  plus-shim/   Fabric API / NeoForge API / 跨版本 compat shim
demo-mod/     原生示例模组
libs/         tiny-remapper、mapping-io、ASM、Gson 等第三方库
docs/         架构、兼容性、矩阵、RIR、爱发电、发布说明与交接文档 HANDOVER.md
docs/logo/    Logo 素材（浅/深色透明主 Logo、SVG、透明图标、favicon、预览）与生成脚本
tools/        矩阵抓取、兼容性扫描、RIR 检查、打包、devkit 冒烟脚本
```

> 许可与版权：AGPL-3.0-or-later + 商业双许可，Copyright (C) 2026 OMS Work!，详见 [LICENSE](LICENSE)、[COMMERCIAL.md](COMMERCIAL.md)、[NOTICE.md](NOTICE.md)。

## 验收

可复现的验收步骤与实测数据见 [docs/ACCEPTANCE.md](docs/ACCEPTANCE.md)。

## 已知问题 / 未完成（明确清单）

> 这一节不"美化"：Minecraft Puzzle 目前**没做好**，下面都是已知的坑。

- **Forge 生态未实现**：只做识别与解释，不加载。
- **NeoForge API 覆盖不完整**：真实整合包实测仍有 4 个模组初始化失败（balm、moonlight、mousetweaks、modernfix）、
  21 项事件监听失败（xaero/OPAC 服务端数据、TerraBlender 生物群系、部分渲染/物品渲染事件等）、2 项事件订阅失败。
- **Mixin 引擎为自研有限实现**：不少 mod 的 mixin 未命中或只部分生效，大量行为靠运行时 compat 兜底。
- **多人联机不完整**：单机进世界已验证；完整多人连接与同步未验证。
- **只验证了 Minecraft 1.21.1 + JDK 21+**；其它版本、其它环境未支持。
- **未做**：版本区间与依赖冲突解决、配置系统、崩溃归因、长时间稳定性/性能测试。
- 测试数据来自 Modrinth 抽样矩阵与一个真实整合包，**不保证**其它整合包/模组可用。

## Logo 与素材

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo/puzzle-logo-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/logo/puzzle-logo-light.png">
    <img src="docs/logo/puzzle-logo-light.png" alt="Minecraft Puzzle logo" width="860">
  </picture>
</p>

极简像素风：**草绿色纯色拼图块图标（上/左凹槽、下/右凸钮）+ PUZZLE 像素字标 + 草绿色方形句点**。全部为透明底、纯平色块，图标为单色填充，没有描边、渐变、纹理或阴影。

- **浅色背景**：`puzzle-logo-light.png` / `puzzle-logo-light.svg`（深色字标 + 草绿句点 + 草绿拼图）
- **深色背景**：`puzzle-logo-dark.png` / `puzzle-logo-dark.svg`（米白字标 + 浅绿句点 + 草绿拼图）
- **透明图标**：`puzzle-mark.png`（512）、`puzzle-favicon.png`（256）
- **效果预览**：`puzzle-logo-preview.png`（浅色 / 深色背景）
- 可用 `python3 docs/logo/make_logo.py` 重新生成全部素材（Pillow + numpy；Minecrafter 字体运行时从 cdnfonts 下载，不随仓库分发）

## 许可

**Copyright (C) 2026 OMS Work!**

Minecraft Puzzle 采用 **AGPL-3.0-or-later + 商业双许可**（dual licensing）：

- **开源许可**：[GNU Affero General Public License v3.0](LICENSE)（AGPL-3.0-or-later）。可自由使用、修改、分发；
  分发或通过网络提供服务时，须按 AGPL-3.0 公开对应源码并保留版权/许可声明。
- **商业许可**：闭源/专有/商业场景，或无法遵守 AGPL-3.0 的用途，需向版权方 **OMS Work!** 另行取得商业授权；
  条款与联系方式见 [COMMERCIAL.md](COMMERCIAL.md)。未取得书面商业授权前，不授予 AGPL 例外。
- `libs/` 下第三方库遵循各自许可（见 [NOTICE.md](NOTICE.md)）；商业许可不包含第三方组件的再许可。
- Mojang 映射、Minecraft 本体/资源与任何模组文件均不随本项目分发，运行时下载/缓存或由用户自备。
- Minecraft Puzzle 与 Mojang / Microsoft 无任何关联。
- 赞助（爱发电）是自愿支持，不是商业许可，也不改变开源许可。
- 项目名称、Logo 与宣传素材（`docs/logo/`）版权归 OMS Work! 所有，随项目按 AGPL-3.0-or-later 提供。

## 自动化验证：Reference Image

不需要人盯着客户端。`./check.sh` 会构建并跑 5 个场景，把日志特征、禁止项、耗时上限、
jar 完整性与体积，与 `reference/reference.json` 里的"参考镜像"逐项比对：

```bash
./check.sh                                  # 全量
python3 tools/reference_check.py --only network
python3 tools/reference_check.py --update   # 改动后重建基线
```

场景：`server` / `client` / `network` / `jij` / `integrity` / `image`（黄金截图，像素容差 1%）以及
`matrix-server` / `matrix-client` / `world` / `mod-integrity` / `mod-duplicates`。
详见 [docs/REFERENCE.md](docs/REFERENCE.md)。

> 注：`matrix/` 下的测试数据（下载的模组、测试世界、日志）**不随仓库分发**；`matrix-*` 场景需要自行用
> `tools/mod_matrix.py` 生成本地矩阵数据后才能运行。

## 兼容性现状（离线体检）

`tools/compat_scan.py` 直接扫描 mods 目录，统计每个 jar 引用了多少 Minecraft Puzzle 尚未提供的 API：

```bash
python3 tools/compat_scan.py "/path/to/mods"
```

对当前 92 个 jar 的 NeoForge 整合包：86 个 NeoForge、5 个 Fabric、1 个未知；
缺失 API 引用从 41,077 降到 **19,563**，链接覆盖率 **57.1%**（补了 `Dist`/`OnlyIn`/
`DeferredHolder`/`IPayloadContext` 与 Deferred 家族），但"无缺失引用"的 jar 仍是 6/92。
原生执行（Native Parity）的规模与阶段计划见 [docs/NATIVE_PARITY.md](docs/NATIVE_PARITY.md)。这不是"能跑"，而是把差距量化出来。
完整报告与提升优先级见 [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)。


## 模组矩阵（Modrinth）

`tools/mod_matrix.py` 可拉取三生态各 200 个模组并做离线扫描与混装启动：

```
Fabric 51.1% 链接覆盖率（30/96 无缺失）
NeoForge 36.6%（9/94）
Forge 9.7%（5/97）
```

混装 60 个 jar 时 34 个模组初始化成功，服务端仍因 Access Widener/映射问题崩溃。
详见 [docs/MATRIX.md](docs/MATRIX.md)。
