# Reference Image（参考镜像）自动检查

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Minecraft Puzzle 的"参考镜像"是**行为快照**：每个场景把「必须出现的日志特征 / 禁止出现的日志特征 /
耗时上限 / jar 完整性指标」固化成 `reference/reference.json`。之后每次改动，跑一遍并与参考比对，
不需要人盯着客户端看。

> 图像比对的稳定性设计：不用标题界面/游戏世界（全景旋转、天气、玩家输入都会变），
> 而是用一个程序控制的 `ReferenceScreen`（纯色块 + 固定文字），并等待启动 Logo 覆盖层消失、
> 跳过首次启动的无障碍引导页。实测两次运行差异 **0.00%**（阈值 1%）。
> 行为日志仍是第一层信号，黄金截图负责抓"画面变了"这类回归。

## 场景

| 场景 | 做什么 | 关键断言 |
|---|---|---|
| `server` | 启动专用服务端（5 个模组） | `Done (`、NeoForge 物品注册、Fabric 物品注册、`SERVER_STARTED`、Mixin tick 钩子 |
| `client` | 启动客户端到可交互主界面（5 个模组） | `[Puzzle] client-ready`、`Sound engine started`、AppleSkin 初始化、客户端接收器注册；禁止崩溃/参数错误 |
| `network` | 服务端 + 客户端自动连接 | `joined the game`、`sent payload`、`received payload` |
| `jij` | 离线跑适配器，扫 AppleSkin 的内嵌 jar | 发现 `appleskin` / `cloth-config`，`JIJ CHECK PASSED` |
| `integrity` | 检查 `build/puzzle.jar` | Mixin service 文件、`puzzle.mixins.json`、内置映射、无签名、jar 体积 ≤ 1.5 MB |
| `image` | 真正的**黄金截图**比对 | 客户端进入固定的 `ReferenceScreen`（纯色 + 固定文字），截图与 `reference/images/scene.png` 做像素容差比对（默认 1%） |

## 用法

```bash
./check.sh                     # build + 全量参考检查
python3 tools/reference_check.py            # 只跑检查
python3 tools/reference_check.py --only network
python3 tools/reference_check.py --update   # 改动后用当前行为重建参考（谨慎）
```

产物：

- `reference/reference.json` —— 参考镜像本体（可提交、可审阅）
- `reference/images/scene.png` —— 黄金截图（`image` 场景的基准）
- `build/reference/logs/*.log` —— 每个场景的完整日志
- `build/reference/latest.json` —— 最近一次检查的结构化结果

## 设计约束

- 每个场景有硬超时（服务端 120 s、客户端 120 s、网络 120 s），失败不会挂死。
- 客户端/服务端进程用进程组终止，避免残留。
- 网络场景使用独立端口，并在场景目录写 `online-mode=false`，不依赖用户已有配置。
- 参考里的耗时上限是「实测 × 2 + 5 s」，避免机器抖动误报。

## 加一个场景

在 `tools/reference_check.py` 里：

1. 写一个 `run_xxx()` 返回 `(Run, log_path)`；
2. 在 `PATTERNS["xxx"]` 写 expect/forbid；
3. 注册到 `SCENARIOS`；
4. `python3 tools/reference_check.py --update --only xxx` 生成基线。


## 紧急挂起与“占位拼图”

当某个场景在运行时出错，RIR 可以**把进程挂起（SIGSTOP）而不是杀掉**，保留现场数据，
并在报告与占位目录里放一块“占位拼图”，等修复后回填。

### 用法

```bash
# 失败即挂起：冻结进程组、保留现场、生成占位拼图
python3 tools/reference_check.py --only server --suspend-on-failure

# 抓完数据后立即清理（不保留冻结进程）
python3 tools/reference_check.py --only server --suspend-on-failure --cleanup-suspended

# 恢复/清理之前遗留的挂起进程
python3 tools/reference_check.py --resume-suspended
python3 tools/reference_check.py --resume-suspended --cleanup-suspended

# 不启动游戏，验证挂起/占位/恢复链路
python3 tools/reference_check.py --self-test-suspend
```

### 保留的数据（`build/reference/suspended/<scenario>-<timestamp>/`）

| 文件 | 内容 |
|---|---|
| `scenario.log` | 该次运行的完整日志 |
| `ps-*.txt` | 进程状态（含 `T` 状态即已冻结） |
| `jstack-*.txt` | 线程栈快照（Java 进程） |
| `crash-reports-*/` | 游戏崩溃报告 |
| `pack-server.json` / `pack-client.json` | 矩阵指标快照 |
| `quarantine*.txt` | 当时的隔离清单 |
| `meta.json` | 场景、问题、PID、环境指纹（JDK / jar / 隔离清单哈希） |
| `index.json`（上级目录） | 所有挂起会话与 PID，供 `--resume-suspended` 使用 |

### 占位拼图（`reference/placeholders/`）

- `<scenario>.json`：`status=placeholder`，记录问题、期望断言、指标与现场目录；
- `<scenario>.svg`：一块虚线拼图轮廓 + 场景名，作为缺口的可视化占位；
- 报告里对应条目带 `suspended` 与 `placeholder` 字段；
- 汇总行会打印：

```
[reference] puzzle pieces: N placed, M placeholder -> scenario...
```

### 注意

- 挂起会**保留**进程（Java 可能仍占内存、端口），默认不自动清理；
- 端口冲突时先 `--resume-suspended --cleanup-suspended`；
- `--update` 时不会挂起（更新基线不应产生冻结进程）。


## JDK 版本诊断

每次启动都会在日志中打印实际运行时：

```
[Puzzle] runtime: java version "21.0.10" ... (/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home)
```

如果某个类文件需要更高的 Java 版本，加载该类时会打印：

```
[Puzzle] ============================================================
[Puzzle] JDK VERSION MISMATCH
[Puzzle]   class: net.caffeinemc.mods.c2me.BlendedNoise
[Puzzle]   needs Java 22+, current runtime is Java 21
[Puzzle]   fix: install a newer JDK and set PUZZLE_JAVA_HOME=/path/to/jdk
[Puzzle]        (or export JAVA_HOME before launching; the launcher prefers JDK 21 by default)
[Puzzle] ============================================================
```

启动器默认优先 JDK 21；需要更新运行时可用：

```bash
PUZZLE_JAVA_HOME=/path/to/jdk-26 ./puzzle
# 或
JAVA_HOME=/path/to/jdk-26 python3 tools/mod_matrix.py pack --loader mixed
```

注意：`tools/mod_matrix.py` 默认使用 JDK 21（可用 `JAVA_HOME` 覆盖）。


## Runtime selection (JDK)

`./puzzle` now selects the **highest installed JDK >= 21** (macOS
`/Library/Java/JavaVirtualMachines/*`, Linux `/usr/lib/jvm/*`). This lets mods shipping newer
class files (e.g. `scalablelux`, class file v69 / Java 25) load without manual flags.

- Pin a specific runtime with `PUZZLE_JAVA_HOME=/path/to/jdk` (or `JAVA_HOME`);
- JDK 21 remains the minimum supported runtime; the loader still reports `JDK VERSION MISMATCH`
  when a class needs a newer runtime than the running one.


## RIR：重复模组检测（mod-duplicates）

同一模组同时存在 Fabric / Forge / NeoForge 变体（或 “unofficial/port” 适配版）时，RIR 可检测并禁用多余副本：

```bash
# 只报告（默认，安全）
python3 tools/reference_check.py --only mod-duplicates

# 写入禁用清单（matrix/disabled.txt），打包/矩阵时排除
python3 tools/reference_check.py --only mod-duplicates --apply-duplicates
```

识别规则：
- 相同 mod id；
- 归一化后的 displayName 相同（忽略 unofficial/port/forge/fabric/neoforge 等词）；
- 归一化文件名主干相同（去掉版本号与加载器标记）。

保留策略：
1. 优先保留上一次矩阵**实际加载成功**的变体（server/client 日志）；
2. 否则按 NeoForge > Forge > Fabric；
3. 同加载器时保留版本号更高者。

说明：跨加载器禁用可能让依赖另一变体类的模组缺类（实测矩阵 352→339、失败 4→7），
因此默认只报告，确认依赖关系后再加 `--apply-duplicates`。
