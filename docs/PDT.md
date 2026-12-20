# PDT — Puzzle Development Tool

> **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

`./pdt` 是开发流程的统一入口，**已用 Go 重写**（源码在 `tools/pdt-go/`）。
Windows PowerShell 使用等价的 `.\pdt.ps1`（`./pdt` 的 shell 包装与 `.ps1` 包装调用同一个 Go 二进制）。
`pdt` 包装脚本会自动检测平台并增量编译到 `build/pdt/pdt-<os>-<arch>[.exe]`；
发布包内置 `tools/bin/` 预编译二进制。**RIR（Reference Image Runtime）是独立组件**，
不通过 PDT 调用；RIR 的用法见 [REFERENCE.md](REFERENCE.md)。

当前版本 **1.2.0**（2026-12-19）：`issues`/`missing`/`audit` 并行化与快速过滤、更广的日志规则与嵌套 jar/常量池扫描、
`audit` 全 Java 源码树未使用 import 检查与 go vet 缓存、`doctor` 自动发现 Git Bash / `PUZZLE_JDK_ROOTS` 中的 JDK 21、
修复 `tools/...` 路径误报与 Windows CRLF 下 gofmt 误报；新增 Go 单元测试。

## 子命令

| 命令 | 作用 |
|---|---|
| `./pdt pick --limit 15 --copy [--platform fabric\|neoforge\|forge] [--pool DIR]` | 从本机 Modrinth / Prism / MultiMC / CurseForge / `.minecraft` 模组池或 `PUZZLE_MOD_POOLS` 按 1.21.1 元数据抽选模组，跳过矩阵已有 id，可复制进 `matrix/mods/<platform>/`；输出扫描/跳过统计与详细错误 |
| `./pdt matrix [--client] [--timeout 300] [--loader mixed\|all\|fabric\|neoforge\|forge] [--mods DIR] [--game-dir DIR]` | 跑加载矩阵（服务端/客户端），结果写 `matrix/pack-*.json`；无 jar / 目录不存在时非零报错，可用 `--mods run-mixed/mods --game-dir run-mixed` 直接复用现有整合包；启动前校验 jar，结果带日志路径与无效 jar 详情 |
| `./pdt issues [--log FILE] [--dir DIR] [--min P0\|P1\|P2] [--out DIR] [--json] [--md] [--fail-on none\|P0\|P1\|P2] [--quiet]` | 并行扫描 Puzzle 开发日志（Minecraft 服务端/客户端、crash report、Java 异常/堆栈、javac/Go 构建日志、Python traceback、shell 报错与通用日志），按侧/模组/类型聚合 P0/P1/P2 并写 `matrix/issues.{json,md}`；`--log -` 可读 stdin，已显式指定但找不到的路径会报错 |
| `./pdt missing [--mods DIR] [--game-jar JAR ...] [--prefix pkg/ ...] [--workers N] [--no-nested] [--limit N] [--json]` | 并行扫描模组 jar（含 `META-INF/jars/` 与 `META-INF/jarjar/` 嵌套 jar）常量池，列出 Puzzle/游戏 jar/`libs` 缺失的 API 类；默认前缀含 NeoForge/Forge/ModLauncher/Architectury/ComputerCraft/Fabric/Sponge/EMI，可用 `--prefix` 替换；报告扫描 jar/嵌套 jar/class 统计、不可读 jar 详情；默认在 `matrix/mods` 不存在时回退 `run-mixed/mods` |
| `./pdt package` | 生成 `dist/Puzzle-<version>/` 与 zip；Go PDT 二进制构建失败、必需文件缺失都会带路径报错 |
| `./pdt audit [--json] [--no-cache]` | 项目级代码体检（各检查并行）：compat 补丁重复注册/未引用/缺源（带行号）、全 Java 源码树（1041 文件）未使用 import、Go gofmt（自动忽略 CRLF）/ go vet（结果按源码+工具链哈希缓存到 `.puzzle-cache/`，`--no-cache` 强制重跑）、shell `bash -n`、Python `ast.parse`、脚本中失效的 `tools/...` 路径引用；写 `matrix/audit.{md,json}` |
| `./pdt status [--json]` | 汇总双端矩阵、问题唯一条数与 P0/P1/P2 事件数、最近一次 audit、缺失 API 数、发布包和最新日志时间 |
| `./pdt doctor [--json]` | 检查 Puzzle 开发环境：仓库入口、Go/gofmt、JDK 21/javac、Python、bash/git、build 产物、mojmap jar、vendored libs、run 目录和日志发现；每项给出 PASS/WARN/FAIL、实测版本/路径与修复提示 |

## `issues` 检查范围

不再只匹配 `mod <id> failed in ...`，而是按规则识别并去重聚合：

- **P0**：模组初始化失败、加载器依赖/解析失败（Fabric/NeoForge/Forge 的 incompatible mod set / failed to load mod 等）、
  事件监听/订阅/Forge 事件派发失败（带 `Caused by` 与首个堆栈帧）、枚举扩展失败、类链接错误
  （`NoClassDefFoundError` / `NoSuchMethodError` / `NoSuchFieldError` / `VerifyError` / `IllegalAccessError` / `AbstractMethodError` /
  `IncompatibleClassChangeError` / `ClassNotFoundException` / `LinkageError`）、JVM 级错误（`OutOfMemoryError` / `StackOverflowError`）、
  注册失败、Minecraft crash report（Description + 异常 + 首个 `at` 栈帧）、javac/Go 编译错误
  （保留 `file:line[:col]` 与后续 symbol/location/源码行）。
- **P1**：Mixin 应用/注入失败（`Mixin apply failed`、`InvalidInjectionException`，带堆栈帧/Caused by）、
  DataFixer 缺失（按 `<entity>` 聚合）、着色器编译/创建失败（按 shader namespace 归属模组）、
  标签缺失警告、数据包/配方/注册表解析失败（含 `invalid resource location`、`duplicate recipe`）、Java 异常/堆栈（带顶层栈帧）、Python traceback
  （带最后 `File ..., line N, in fn`）、shell 脚本错误（`file: line N`）、其它 ERROR。
- **P2**：`Can't keep up!` 卡顿（保留实际落后 ms/ticks）、启动耗时（`Done (...)`、
  `Dedicated server took ...`）、blockstate/model 变体缺失与缺失贴图/贴图精灵/资源警告（按资源/base model 聚合并带 mod）、
  Mixin 可选目标探测（`[mixin/WARN] Error loading class` 等，单独归为 `MixinProbe`，不误报为链接错误）、
  Mixin / Loader 警告（AW 未应用按模板、数量归一）、缺失翻译等本地资源 WARN、外部网络/连接失败、其它 WARN。

日志文件级分析并行执行（`runtime.NumCPU()` 个 worker），单文件逐行分析先做关键词快速过滤；多日志合并在文件顺序上确定性合并，`FirstSeen`/samples 顺序保持稳定。

问题条目包含 `side`（client/server/build/tool，从文件名或日志类型推断）、`mod`（从命名空间/资源 ID 提取）、
`category`、`message` 聚合键、`detail`（根因/栈帧/编译上下文）、`count`、`samples`、`files`、`first_seen`。
`--fail-on P0` 在存在对应级别时返回非零，可直接接入 CI / `check.sh`（按全部检测结果判断，不受 `--min` 过滤影响）。
`--json` 输出结构化报告，Markdown 表格包含 `detail` 与 `first_seen` 两列，便于直接定位日志行。

示例：

```bash
./pdt issues --log path/to/puzzle.log --min P2
./pdt issues --dir run-mixed
./pdt issues --log run-mixed/logs/latest.log --json --no-write
./pdt issues --log build.log --log crash-reports/crash.txt --md
./build.sh 2>&1 | ./pdt issues --log -
./pdt issues --fail-on P0 --quiet
./pdt matrix --mods run-mixed/mods --game-dir run-mixed --timeout 300
./pdt doctor
```

未指定 `--log` / `--dir` 时自动扫描 `matrix/packs/*/{server,client}.log`、
`matrix/packs/*/crash-reports/*.txt`、`run-*/logs/latest.log`、`run-*/crash-reports/*.txt`、
`logs/latest.log`、`build/*.log`。`--dir` 支持 run 目录、日志目录、`crash-reports/*.txt`、`hs_err_pid*.log`；
显式传入不存在或没有日志的路径会直接报错而不是静默回退。

## 建议的轮次流程

```bash
./pdt doctor                     # 环境预检（JDK 21/Go/Python/游戏 jar）
./pdt pick --limit 15 --copy     # 抽新模组
./pdt matrix                     # 服务端
./pdt matrix --client            # 客户端
./pdt issues                     # 登记问题（攒批，不逐项修）
./pdt audit                      # 项目级代码体检
./pdt status                     # 汇总当前状态
```

修复批次完成后，再独立运行 RIR：

```bash
python3 tools/reference_check.py --only matrix-server,matrix-client,mod-integrity,world
```

## 产物

- `matrix/issues.json` / `matrix/issues.md`：问题账本（按 side / mod / 类型 / 根因，带 detail 与 first_seen）；
- `matrix/audit.md` / `matrix/audit.json`：项目代码体检报告；
- `matrix/missing-apis.md` / `matrix/missing-apis.json`：缺失 API 清单与扫描告警；
- `matrix/pack-server.json` / `matrix/pack-client.json`：矩阵结果（含日志路径与无效 jar）；
- `dist/Puzzle-<version>.zip`：发布包。


## 开发期静音

PDT 启动的客户端会设置 `PUZZLE_DEV=1`，加载器据此在启动前把 `options.txt` 中所有
`soundCategory_*` 写为 `0.0`（仅开发运行，发布版直接 `./puzzle` 不受影响）。


### `./pdt missing`

扫描 `matrix/mods`（不存在时回退 `run-mixed/mods`，显式 `--mods` 缺失则报错）中所有 class 的常量池，列出被引用但 Puzzle/游戏 jar 未提供的
NeoForge / Forge / Architectury / ComputerCraft / Fabric API / Sponge API 类（可用 `--prefix` 替换），输出：

- `matrix/missing-apis.md`：按引用它的模组数量排序的清单，含 jar/class 扫描统计和不可读 jar 告警；
- `matrix/missing-apis.json`：机器可读版本（`--json` 输出带统计与告警的报告）。

用途：不再靠逐个失败试错，直接看到“哪些 API 面还没覆盖、被多少模组依赖”。
注意：Forge 专属包（`net/minecraftforge/*`）属于已知不支持面，主要关注
`net/neoforged/*` 与 Fabric API 的缺口。


### 从 Modrinth 扩充矩阵

本地模组池抽尽后，用 `tools/fetch_mods.py` 从 Modrinth 拉取热门 1.21.1 模组：

```bash
python3 tools/fetch_mods.py --loader neoforge --limit 10
python3 tools/fetch_mods.py --loader fabric --limit 10
```

- 自动跳过矩阵中已存在的 mod id；
- 按 `downloads` 排序取 1.21.1 对应 loader 的最新版本；
- 下载到 `matrix/mods/<loader>/`，随后照常 `./pdt matrix` / `./pdt issues`。

注意：同一 mod 的 Fabric 与 NeoForge 变体不要同时保留（类签名可能不同），
保留与运行平台一致的一份即可。
