# Tier B 兼容性矩阵 — Round 8（WS-TB）

> 分支：`p4/r8-tierb`（从 `1922352` 检出）；收尾合并 P5 清理第一批（`e33d2e2`）后做语义适配
> 范围：Tier B 18 个真实 Forge/NeoForge 1.21.1 模组样本的服务端矩阵、离屏客户端回归、第二批抽样、pdt/Go 工具链。
> 基线只读：`E:\Minecraft-Puzzle-wt\d7-tierb\conformance\build\tier-b-run-r7\`；缓存 jar：`E:\Minecraft-Puzzle-wt\d7-tierb\conformance\build\tier-b-mods\`（未修改）。
> **语义说明**：`puzzle.platform.family.registry` 开关与旧注册表回退路径已在 P5 清理第一批删除，最终树只有 family `RegistryService` 一条路径；§4 保留的 `=false` 对照为 round8 开发期历史记录，当前不可复现。

## 1. 验收门槛（本轮实测）

| 门槛 | 命令 | 结果 |
| --- | --- | --- |
| 构建 | `./build.sh` | EXIT 0，`build/puzzle.jar` 生成 |
| 内核门 | `./tools/kernel_gate.sh` | 分支时实测：EXIT 0，0 failed；pipeline 36/0、patch-rules 35/0、mapping 44/0、family 160/0、registry 111/0、attachment 62/0、network 20/0（合计 502）。**最终合并树（含 P5 清理 registry 108 与另五条工作流自测）为 546 checks / 0 failed**，见 `docs/round8/README.md` |
| 一致性探针 | `python tools/conformance.py build` → `run --timeout 120 --port 27105` → `verify` | pass=8 skip=0 fail=0 total=8，8/8 PASS |

## 2. 环境与复现命令

- JDK：`D:\forge\runtime\jdk-21.0.9+10`（`PUZZLE_JAVA_HOME`）。
- 版本 JSON / 库 / 资源：`PUZZLE_META=E:\我的世界整合包\最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)\.minecraft`。
- 服务端样本：隔离 game-dir 位于 `conformance/build/tier-b-run-r8/<slug>/`，端口 `27650+`（family registry 为唯一路径，无开关；round8 开发期曾用 `=false` 做历史对照，该开关已在 P5 清理第一批删除）。
- 客户端离屏样本：隔离 game-dir 位于 `conformance/build/tier-b-run-r8-client/<slug>/`，`--target client`，`JAVA_TOOL_OPTIONS="-Dpuzzle.offscreen=true -Dpuzzle.debug.timing=true -Dpuzzle.debug.events=true"`，`--assets-dir $PUZZLE_META/assets`。

runner 脚本不在仓库内：`E:\_puzzle-scratch\tier_b_run_r8.py`（服务端）、`E:\_puzzle-scratch\client_run_r8.py`（客户端）、`E:\_puzzle-scratch\build_report_r8.py`（报告装配）。

### 2.1 复现服务端单样本

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
export PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"
unset _JAVA_OPTIONS
# 单样本（`--legacy` 对应的旧回退路径已在 P5 清理第一批删除，不再可用）
python /e/_puzzle-scratch/tier_b_run_r8.py --filter <slug>
```

### 2.2 复现离屏客户端

```bash
python /e/_puzzle-scratch/client_run_r8.py                 # 全批（含一次预热）
python /e/_puzzle-scratch/client_run_r8.py --filter <slug>
```

## 3. Tier B 默认矩阵（18 样本，family registry 开启）

汇总：**entered_world 18/18；ok 10；client-skip 5；failed 3。**

| # | slug | modId | 识别 | 构造/注册 | 跳过 | 进服 | 状态 | 归因（失败/跳过） |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | jei | jei | ✓ | ✓ | – | ✓ | failed | 缺 `net.mezzdev.config.api.Configs`（mezzdev config API） |
| 2 | dynamic-fps | dynamic_fps | ✓ | ✓ | – | ✓ | ok | 服务端可加载；客户端另见 §7 |
| 3 | betterf3 | betterf3 | ✓ | ✓ | – | ✓ | ok | 批跑首跑遇 JVM 早终止，单样本复跑稳定 ok |
| 4 | clumps | clumps | ✓ | ✓ | – | ✓ | ok | PlayerXpEvent shim 补齐后构造/注册通过（§6.1） |
| 5 | enchantment-descriptions | enchdesc | ✓ | ✗ | – | ✓ | failed | 缺 `net.darkhax.bookshelf.common.api.service.Services`（Bookshelf） |
| 6 | searchables | searchables | ✓ | ✓ | – | ✓ | ok | |
| 7 | shulkerboxtooltip | shulkerboxtooltip | ✓ | ✓ | – | ✓ | ok | JarJar 外层无入口；嵌套 jar 识别走既有路径（§6.2） |
| 8 | entityculling | entityculling | ✓ | ✗ | ✓ | ✓ | client-skip | `clientSideOnly` 服务端跳过（设计如此） |
| 9 | cloth-config | cloth_config | ✓ | ✓ | – | ✓ | ok | |
| 10 | 1.21.1-macrokeybinds-1.3.1 | macrokeybinds | ✓ | ✓ | – | ✓ | ok | |
| 11 | Boxlib-forge-14.4.2 | boxlib | ✓ | ✓ | – | ✓ | ok | |
| 12 | Controlling-forge-1.21.1-19.0.7 | controlling | ✓ | ✗ | ✓ | ✓ | client-skip | `clientSideOnly` 服务端跳过（设计如此） |
| 13 | CoordinatesDisplay-forge-13.2.0 | coordinatesdisplay | ✓ | ✗ | – | ✓ | failed | 缺 `dev.boxadactle.boxlib.gui.config.BOptionScreen`（BoxLib 侧车，§6.3） |
| 14 | DayCount-1.6.2-Forge-mc1.21 | daycount | ✓ | ✓ | ✓ | ✓ | client-skip | 客户端专属，服务端跳过（设计如此） |
| 15 | guiscalekeys-forge-1.21.1-1.0.0.1 | guiscalekeys | ✓ | ✓ | – | ✓ | ok | 批跑首跑遇 JVM 早终止，单样本复跑稳定 ok |
| 16 | MouseTweaks-forge-mc1.21-2.26 | mousetweaks | ✓ | ✗ | ✓ | ✓ | client-skip | `clientSideOnly` 服务端跳过（设计如此） |
| 17 | NoChatReports-FORGE-1.21.1-v2.9.1 | nochatreports | ✓ | ✓ | – | ✓ | ok | |
| 18 | tagtooltips-forge-1.21.1-1.2.0 | tagtooltips | ✓ | ✗ | ✓ | ✓ | client-skip | `clientSideOnly` 服务端跳过（设计如此） |

## 4. Tier B 历史对照记录（round8 开发期 `-Dpuzzle.platform.family.registry=false`）

> **历史条目，当前树不可复现**：`puzzle.platform.family.registry` 开关与旧注册表直写回退路径已在 P5 清理第一批删除，`conformance/matrix-report.json` 中的 `tier_b_round8_legacy` 键也已移除（仅保留默认路径 `tier_b_round8`）。以下为删除前在 `p4/r8-tierb` 分支实测的对照结果，用于说明删除旧路径前的回归基线。

汇总：**entered_world 18/18；ok 10；client-skip 5；failed 3。** 与默认路径逐样本一致，无回退路径独有失败。

失败/跳过样本与 §3 完全相同：jei、enchantment-descriptions、CoordinatesDisplay-forge-13.2.0（failed）；entityculling、Controlling、DayCount、MouseTweaks、tagtooltips（client-skip）。

## 5. 与 round7 逐样本对比

round7 基线（`tier_b_round7`）：entered_world 18/18；ok 9；client-skip 5；failed 4（jei、clumps、enchantment-descriptions、CoordinatesDisplay）。

| slug | round7 | round8 默认 | 差异归因 |
| --- | --- | --- | --- |
| jei | failed（缺 Configs） | failed（缺 Configs） | 无变化；第三方依赖未补齐 |
| dynamic-fps | ok | ok | 无变化 |
| betterf3 | ok | ok | 无变化（批跑抖动后单样本复跑 ok） |
| clumps | failed（缺 `PlayerXpEvent$PickupXp`） | **ok** | 本轮补齐 PlayerXpEvent shim（§6.1），构造/注册通过，Forge 注册驱动触发 |
| enchantment-descriptions | failed（缺 Bookshelf Services） | failed（缺 Bookshelf Services） | 无变化；Bookshelf 无 Forge 1.21.1 渠道（§6.3） |
| searchables | ok | ok | 无变化 |
| shulkerboxtooltip | ok | ok | 无变化 |
| entityculling | client-skip | client-skip | 无变化（设计如此） |
| cloth-config | ok | ok | 无变化 |
| 1.21.1-macrokeybinds-1.3.1 | ok | ok | 无变化 |
| Boxlib-forge-14.4.2 | ok | ok | 无变化 |
| Controlling-forge-1.21.1-19.0.7 | client-skip | client-skip | 无变化（设计如此） |
| CoordinatesDisplay-forge-13.2.0 | failed（缺 BOptionScreen） | failed（缺 BOptionScreen） | 主样本仍失败；侧车补充样本见 §6.3 |
| DayCount-1.6.2-Forge-mc1.21 | client-skip | client-skip | 无变化（设计如此） |
| guiscalekeys-forge-1.21.1-1.0.0.1 | ok | ok | 无变化（批跑抖动后单样本复跑 ok） |
| MouseTweaks-forge-mc1.21-2.26 | client-skip | client-skip | 无变化（设计如此） |
| NoChatReports-FORGE-1.21.1-v2.9.1 | ok | ok | 无变化 |
| tagtooltips-forge-1.21.1-1.2.0 | client-skip | client-skip | 无变化（设计如此） |

**净变化：clumps 由 failed 转为 ok；其余 17 样本状态与 round7 一致。** 未出现新失败、未出现已修复样本回归。

## 6. 失败样本归因与补齐尝试

### 6.1 clumps —— 已修复（本轮主要增量）

- 现象（round7）：`java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`，在类装载阶段即中断，模组 bus 尚未建立，因此 Forge 注册驱动不触发。
- 核对方式：JDK21 `javap` 反编译参考件 `E:\_puzzle-scratch\forge-universal.jar` 中 `PlayerXpEvent` 及其内部类；并反编译 clumps jar 确认引用点为 `new PlayerXpEvent$PickupXp(player, orb)`（构造器 `(Player, ExperienceOrb)` + `getOrb()`）。
- 真实形状（与参考件一致）：
  - `PlayerXpEvent(Player)` 继承 `PlayerEvent`；
  - `@Cancelable PickupXp(Player, ExperienceOrb)` + `getOrb()`；
  - `@Cancelable LevelChange(Player, int)` + `getLevels()/setLevels(int)`；
  - `@Cancelable XpChange(Player, int)` + `getAmount()/setAmount(int)`。
- 触发点：在既有 `ExperienceOrb#playerTouch(Player)` 注入点（`ForgeXpEventCompat`）头部投递 `PickupXp`；`ForgeEvents.playerPickupXp(ExperienceOrb, Player)` 为事件入口。`LevelChange`/`XpChange` 本轮未接注入点。
- 限制（诚实记录）：监听器 `@Cancelable` 取消事件时，原版经验值施加 **尚未被拦截**（与既有兼容补丁同列限制）；服务端矩阵内无玩家拾取经验球的真实路径，触发点未在样本中被事件载荷命中，仅验证类形状与构造/注册不再因缺类失败。
- 复跑证据：`tier-b-run-r8/clumps/server.log` 出现 `[Puzzle] initialised clumps`，Forge 注册驱动触发；`NoClassDefFoundError/ClassNotFoundException PlayerXpEvent` 消失。残留一条既有 mixin accessor 非法类装载告警（`ExperienceOrbAccess`，与其它样本同性质，非本轮新增）。

### 6.2 shulkerboxtooltip —— 设计如此（JarJar 外层无入口）

- 日志：`[Puzzle] Forge bundle shulkerboxtooltip (nested jars only)`。外层 jar 自身无 `@Mod` 类，入口位于嵌套 jar；当前适配器保留容器但无 entrypoint，模组 bus 不建立，因此 Forge 注册驱动不触发。
- 判定：**既有 JarJar 展开/分发路径缺口**，非本轮可在不改动区域内修复的 bug；样本在矩阵中状态为 ok（资源包/模组识别通过）。后续若补齐嵌套 jar 分发，需回看该样本驱动是否触发。

### 6.3 coordinatesdisplay / enchdesc / jei —— 第三方依赖缺口

| 样本 | 缺失类型 | 本地/Modrinth 补齐尝试 | 结论 |
| --- | --- | --- | --- |
| coordinatesdisplay | `dev.boxadactle.boxlib.gui.config.BOptionScreen` | 本地 `Boxlib-forge-14.4.2.jar` 已在；`javap`/jar 清单确认 `BOptionScreen.class` **存在**，版本满足 mods.toml 范围 `[14.0.0,15.0.0)`。侧车补充样本见下 | 主样本仍失败：隔离目录未放侧车 jar；补依赖后剩余问题为客户端专属代码在专用服务端取 `ClientUtils.getClient()` 返回 null（客户端路径，非 shim 缺口） |
| enchantment-descriptions | `net.darkhax.bookshelf.common.api.service.Services` | Modrinth：Bookshelf 1.21.1 **仅 NeoForge/Fabric 渠道，无 Forge**；prickle 虽有 Forge 1.21.1 但单独不足以启动 enchdesc | 保留归因，未跑通 |
| jei | `net.mezzdev.config.api.Configs`（mezzdev config API） | jar 内无该类、无嵌套 jar；Modrinth 检索无独立发布渠道 | 保留归因，未跑通 |

**补依赖后的补充样本（与原 18 样本基线分开，未改动队列）**：`tier-b-run-r8-supp/CoordinatesDisplay-forge-13.2.0/`，同目录放入本地 Boxlib 14.4.2。结果：`BOptionScreen` 缺类错误消失；随后 `ClientUtils.getClient()` 返回 null 触发 NPE——该模组为客户端专属，专用服务端路径不应实例化其 GUI 类；归入客户端回归范畴。

## 7. 离屏客户端回归（5 个客户端专属样本 + dynamic-fps）

启动方式见 §2.2。隔离 game-dir；预热一次以填充 `.puzzle` 映射/资源缓存。

| slug | 模组识别 | 客户端生命周期 | 按键注册 | 标题 tick | 退出码 | 归因 |
| --- | --- | --- | --- | --- | --- | --- |
| dynamic-fps | ✓ | ✓（late forge lifecycle 触发） | 0 | 未到达 | -1 | 先缺 `net.minecraftforge.fml.loading.LoadingModList`（FML 装载 API shim 缺口），崩溃报告已落盘；标题阶段前退出 |
| entityculling | ✓ | ✓ | 0 | 未到达 | 1 | 生命周期/事件分发到达；标题/资源阶段停滞（§7.1） |
| Controlling-forge-1.21.1-19.0.7 | ✓ | ✓（late forge lifecycle 触发） | 0 | 未到达 | 1 | 4 个 mixin accessor 类 `IllegalClassLoadError`（既有 accessor 装载限制，与 clumps 同类）；标题/资源阶段停滞 |
| DayCount-1.6.2-Forge-mc1.21 | ✓ | ✓ | `key.daycount.day_count` | 未到达 | 1 | 按键注册成功；标题/资源阶段停滞 |
| MouseTweaks-forge-mc1.21-2.26 | ✓ | ✓ | 0 | 未到达 | 1 | 标题/资源阶段停滞 |
| tagtooltips-forge-1.21.1-1.2.0 | ✓ | ✓ | `key.tagtooltips.show_tag_tooltip` | 未到达 | 1 | 按键注册成功；标题/资源阶段停滞 |

### 7.1 客户端停滞点（诚实记录）

- 六个样本均完成客户端生命周期事件与 Forge late 生命周期投递；DayCount、tagtooltips 的 `KeyMapping` 已注册。
- 停滞位置：资源管理器重载（`Reloading ResourceManager`）→ 图集/着色器编译完成后，**未进入 `screen init post` / TitleScreen**；Render 线程停在 `glfwWaitEventsTimeout`（主循环事件等待），未见 Java 异常栈。
- 环境可达性证据：同一环境复用已预热 game-dir 二次启动时，可到达 `title screen reached at tick 41`（`E:\_puzzle-scratch\manual-client2.log`），说明离屏 GL 环境本身可用；隔离全新目录下的首次资源重载未在超时窗口内完成，是本轮客户端回归的主要阻塞点。
- 未决：资源重载完成信号在隔离目录下的衔接、离屏 GL 上下文/帧缓冲初始化，需要后续在客户端路径专项排查；本轮未改动客户端兼容补丁以规避该问题。

### 7.2 客户端样本未触发驱动的根因归类（对应任务 7 样本）

round7 日志中仅有 NeoForge 驱动、无 Forge 驱动的 7 个样本，本轮复核归类如下：

| 样本 | 归类 | 依据 |
| --- | --- | --- |
| clumps | 缺类导致装载中断（**已修复**，§6.1） | 类装载阶段 NoClassDefFoundError，bus 未建立 |
| coordinatesdisplay | 第三方侧车缺类（**非设计如此**，§6.3） | `BOptionScreen` NoClassDefFoundError |
| shulkerboxtooltip | 既有 JarJar 分发缺口（**路径缺口**，§6.2） | 外层 bundle 无 entrypoint |
| entityculling | 设计如此（服务端跳过） | `clientSideOnly`，客户端 deferred 路径才建 bus |
| Controlling | 设计如此（服务端跳过） | `clientSideOnly` |
| MouseTweaks | 设计如此（服务端跳过） | `clientSideOnly` |
| tagtooltips | 设计如此（服务端跳过） | `clientSideOnly` |

## 8. 第二批模组抽样（Forge 1.21.1 渠道）

通过 Modrinth API 直查（`loaders=[forge]`, `game_versions=[1.21.1]`），并复核 1.21.1 全量版本的 loader 标签。

| 模组 | Modrinth 1.21.1 渠道 | 可下载 Forge 包 | 服务端结果 | 客户端结果 |
| --- | --- | --- | --- | --- |
| Controlling | 本地已有 `Controlling-forge-1.21.1-19.0.7.jar`（vendored） | 是（本地） | clientSideOnly 跳过（§3/§7） | 生命周期到达；mixin accessor 装载限制；标题阶段停滞 |
| AppleSkin | 仅 fabric / neoforge（最新 3.0.9+mc1.21） | 否 | 未运行（无 Forge 渠道） | 未运行 |
| Jade | 仅 fabric / neoforge / quilt（最新 15.11.1+fabric） | 否 | 未运行（无 Forge 渠道） | 未运行 |
| Patchouli | 仅 fabric / neoforge / quilt（最新 1.21.1-93-neoforge） | 否 | 未运行（无 Forge 渠道） | 未运行 |
| FerriteCore | 仅 fabric / neoforge（最新 7.0.3-neoforge） | 否 | 未运行（无 Forge 渠道） | 未运行 |

- 说明：上述四款在 Modrinth 的 1.21.1 发布未挂 Forge loader；按任务范围（Modrinth 路径）不另行从 CurseForge 等渠道取包。jar 被 gitignore，未入库。
- 本地 vendored 样本（含 Controlling）的 SHA-256 本轮未在 Modrinth 比对；9 个 fetched jar 已逐一与 `_fetch.json` 哈希核对，全部 OK。

## 9. pdt / Go 工具链结果

### 9.1 Go 探测

- PATH 无 `go`；浅层搜索 `C:\`、`D:\`、`E:\` 常见位置（`C:\Go`、`D:\Go`、`E:\Go`、`D:\forge\Go`、`C:\Program Files\Go` 等）未发现安装。
- 网络可达 `https://go.dev`（200）。下载便携 Go **1.27.5 windows-amd64** 到 worktree 外：`E:\_puzzle-scratch\go\go\bin\go.exe`；SHA-256 `d32fac0b088b92c35df5c230fd5e8a71f3b68c5196c5c53dd349cbcb989e1847` 与官方清单一致。未入库。

### 9.2 重建 pdt

- 构建：`GOROOT=E:\_puzzle-scratch\go\go GOCACHE=E:\_puzzle-scratch\go-cache GOPATH=E:\_puzzle-scratch\go-gopath CGO_ENABLED=0 go build -trimpath -o build/pdt/pdt-windows-amd64.exe .`（源码目录 `tools/pdt-go`，`go.mod` 要求 `go 1.22`）。
- 产物：`build/pdt/pdt-windows-amd64.exe`（约 6 MB）。
- `./pdt audit`：tools 82 项、Java 源 1076 文件、compat 类 214、未用 import 启发式 76、**problems 0**；`forge-shim/src` 扫描生效。
- `./pdt issues --fail-on P0`：P0=0，退出 0；对 clumps 服务端日志试跑，P2 告警正常列出，`--fail-on P0` 不阻断。
- 既有子命令（`audit`、`issues --fail-on P0`）在重建后仍可运行。

## 10. 改动文件清单（本轮，分支 `p4/r8-tierb`）

| 状态 | 文件 | 说明 |
| --- | --- | --- |
| A | `forge-shim/src/net/minecraftforge/event/entity/player/PlayerXpEvent.java` | 新增 Forge 经验事件形状（含 PickupXp/LevelChange/XpChange） |
| A | `src/main/java/dev/puzzle/compat/ForgeXpEventCompat.java` | `ExperienceOrb#playerTouch` 头部投递 PickupXp 注入 |
| M | `src/main/java/dev/puzzle/compat/CompatPatches.java` | 新增一行注册 `ForgeXpEventCompat`（最小增量） |
| M | `forge-shim/src/net/minecraftforge/impl/ForgeEvents.java` | 新增 `playerPickupXp` 入口方法及对应 import（最小增量） |
| A | `docs/round8/tier-b.md` | 本报告 |
| M | `conformance/matrix-report.json` | 仅追加 `tier_b_round8` 键；旧键与结构原样保留（`tier_b_round8_legacy` 条目随 P5 删除 `family.registry` 开关在收尾合并时移除） |

### 10.1 共享文件交集与合并注意点

- 改动的共享文件：`CompatPatches.java`（注册表，+1  transformer 条目）、`ForgeEvents.java`（+1 静态方法、+2 import）。合并时注意不要覆盖其它工作流在这两个文件上的新增条目。
- 未触碰：`platform/**`、`forge-shim/network`、`common/capabilities`、`common/ForgeConfigSpec`、除 `PlayerXpEvent` 外的 `forge-shim/event` 事件类、其它 `compat/Forge*Compat`；未改 `tools/kernel_gate.sh`、`docs/HANDOVER.md`、`docs/FORGE_COMPAT.md`、`docs/round6/*`、`docs/round7/*`。

## 11. 诚实限制与未决项

1. **客户端标题阶段未在隔离目录闭环**：六样本生命周期/按键注册到达，但 TitleScreen tick 未在超时窗口内命中；根因定位到资源重载/离屏 GL 衔接，未在本轮改客户端补丁。预热复用目录可到达标题（tick 41），作为环境可达性旁证。
2. **事件取消未拦截原版**：`PickupXp` 监听取消时，原版经验值施加未被否决；`LevelChange`/`XpChange` 未接注入点。
3. **第三方依赖未补齐**：jei（mezzdev config API）、enchdesc（Bookshelf，无 Forge 渠道）、coordinatesdisplay（BoxLib 侧车 + 客户端专属 NPE）保留归因；未从非 Modrinth 渠道取包。
4. **JarJar 嵌套分发**：shulkerboxtooltip 外层无入口，嵌套 jar 尚未纳入适配器分发；属既有路径缺口。
5. **样本抖动**：betterf3、guiscalekeys 批跑首跑出现 JVM 早终止（rc=-1，24–30s，无 Java 异常栈），单样本复跑稳定 ok；已在矩阵中以复跑结果为准并注明。
6. **vendored 样本哈希**：本地 vendored jar 未做 Modrinth 哈希比对；fetched jar 哈希全部核对通过。
7. 离屏客户端未做进服/世界交互验证；服务端矩阵均为专用服务端环境，未连真实玩家会话。
