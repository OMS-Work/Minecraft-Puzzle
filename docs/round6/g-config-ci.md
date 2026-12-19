# Round 6 · WS-G 阶段 G：配置 / 资源包外围 + Tier A 全入 CI

- 工作流：WS-G（P4 阶段 G）
- 分支：`p4/g-config-ci`（基线 `forge-compat-p4-stage-bch` 440e676）
- 日期：2026-12-19
- 依据：《Forge 块路线纠正与重构方案》§3.5 / §4.1 / §6；[ADR-0003](../adr/0003-platform-forge-family.md) §3 阶段 G；[ADR-0009](../adr/0009-forge-family-config-ci.md)
- 范围约束：本波次只在独立 worktree 内读写与提交；未改动 `tools/kernel_gate.sh`、共享 kernel selftest、probe-mixin 源码；未 push 远端。

## 1. 本次交付

### 1.1 数据包 / 资源包外围（probe-resource）

- 探针 jar 内按真实 SERVER_DATA 布局打包条目：`data/probe-resource/probe.json`（新增资源文件）。
- `ProbeResource` 构造时经探针自身类加载器资源流回读该条目，打印命名空间、id、字节数与路径：
  - `[probe-resource] loaded probe=probe-resource bytes=194 path=data/probe-resource/probe.json packType=SERVER_DATA location=probe-resource:probe.json`
- 边界（如实记录）：当前 lane 尚未桥接 vanilla `ReloadableServerResources` / 数据包重载监听；回读走的是探针 jar 内类加载器资源路径（条目在 jar 内的同一路径）。ResourceManager 重载路径接入后，应改为服务端资源重载后按 `ResourceLocation` 定位。

### 1.2 配置规范（ForgeConfigSpec 真实加载 / 读写 TOML）

- `probe-resource` 注册一条 COMMON `ForgeConfigSpec`：`enabled`（布尔，默认 true）、`ticksPerSecond`（1–100，默认 20）。
- 生命周期顺序：构造注册 → `ForgeConfigRegistry.loadAll()` 在 `FMLCommonSetupEvent` 前经 NightConfig 读取 `config/probe-resource-common.toml`、`correct()` 纠偏补默认、`acceptConfig()` 挂到 spec 并落盘 → common-setup 监听器读值。
- 实测证据（首次冷启动，TOML 不存在）：
  - `[Puzzle] loaded Forge config probe-resource-common.toml for probe-resource (COMMON, corrections=2)`
  - `[probe-resource] config enabled=true ticksPerSecond=20`
  - 往返写：`ticksPerSecond.set(21)` → `spec.save()` → 清缓存回读 → `[probe-resource] config roundtrip ticksPerSecond=21`
  - 落盘 TOML：`enabled = true`、`ticksPerSecond = 21`。
- 边界：COMMON 配置在服务端专用环境加载并验证；CLIENT/COMMON/SERVER 三档的客户端侧读写、配置事件回调（`ModConfigEvent`）与档位隔离尚未在本 lane 回归。

### 1.3 Tier A 全入 CI（conformance 断言 + gate 脚本）

- `tools/conformance.py` 新增逐探针契约断言：
  - 期望串来自各探针 `probe.json` 的 `expectedRuntimeLog` / `expectedLines`；未声明时退化为探针自身 `[<id>]` 前缀存在性检查。
  - 状态：`pass`（全部期望串命中）/ `missing`（编译通过但有期望串缺失）/ `skipped`（探针编译被跳过，不计失败）。
  - 结果作为**附加字段** `probeContracts` 写入 run 记录与 `report.json`；原有 `probeLines` / `failureLines` / `tierA` / `run` 键保持向后兼容。
- 新增子命令 `verify`：读取 `report.json` 与运行日志，逐探针打印 PASS/FAIL/SKIP，存在 `missing` 时退出码 1；`run` 维持宽松退出码（环境跳过记 SKIP，不伪造 PASS）。
- 新增 `tools/tier_a_gate.sh`：`build` → `run --timeout`（端口/超时可用 `TIER_A_PORT` / `TIER_A_TIMEOUT` 覆盖）→ `verify` → `report`；JDK 21 与 Python 经 `tools/shell/portable.sh` 解析，复用既有环境变量。

## 2. 实跑记录（本 worktree，Windows + Git Bash）

### 2.1 内核门禁回归 `./tools/kernel_gate.sh`（退出码 0）

| 自检 | 结果 |
| --- | --- |
| boundaries（I1/I2） | files=34 packages=6 violations=0 advisories=13，PASS |
| kernel-pipeline | checks=36 failures=0 |
| patch-rules | 35 passed, 0 failed |
| kernel-mapping | checks=44 failures=0 |
| platform-forge-family | 160 passed, 0 failed（AT 561 条 / 352 类 / 558 生效规则） |

### 2.2 Conformance 编译 `python tools/conformance.py build`（退出码 0）

- `compiled=8 skipped=0`，8 个探针全部打包到 `conformance/build/mods/`。
- `probe-resource.jar` 条目确认含 `data/probe-resource/probe.json`。

### 2.3 服务端烟测 `python tools/conformance.py run --timeout 120 --port 25931`（退出码 0，status=pass）

- `Done (7.123s)!`，`[probe-lifecycle] server started` 已投递。
- 8 探针关键输出（按日志顺序）：

| 探针 | 关键行 | 契约 |
| --- | --- | --- |
| probe-at | `[probe-at] constructed` | PASS |
| probe-capability | `[probe-capability] constructed` | PASS |
| probe-lifecycle | `[probe-lifecycle] constructed` → `common setup` → `load complete` → `server started` | PASS |
| probe-linkage | `[probe-linkage] constructed, props=net.minecraft.world.item.Item$Properties@…` | PASS |
| probe-network | `[probe-network] constructed, channel=SimpleChannel[probe-network:main]` | PASS |
| probe-registry | `[probe-registry] constructed` → `item present=true resolved=probe-registry:probe_item` | PASS |
| probe-resource | `loaded probe=probe-resource bytes=194 …`；`loaded Forge config probe-resource-common.toml (COMMON, corrections=2)`；`config enabled=true ticksPerSecond=20`；`config roundtrip ticksPerSecond=21` | PASS |
| probe-mixin | Mixin 应用失败：`InvalidInjectionException`（`@At("CONSTANT") … getScore()I merged by ExtrasProbeMixin`）；hook `[probe-mixin] tickServer hook reached` 未出现 | FAIL（missing，未谎报） |

### 2.4 契约断言 `python tools/conformance.py verify`（退出码 1）

- `pass=7 skip=0 fail=1 total=8`；未通过：`probe-mixin`（missing: `[probe-mixin] initialised`）。
- `python tools/conformance.py report`（退出码 0）：Tier A `compiled=8 skipped=0`，`probeContracts` 已并入 `tierA` 与 `run`。

> 说明：`probe-mixin` 由 WS-P3 正在修；其 `probe.json` 期望前缀（`[probe-mixin] …`）与加载器实际打印前缀（`[Puzzle] probe-mixin …`）不一致，且真正契约是 tickServer hook。本波次未改其源码与元数据，断言按实记录为 FAIL，待 P3 落地后复核。

## 3. 诚实限制 / 未覆盖项

1. 数据包回读走类加载器资源路径，尚未经过 ResourceManager / 重载监听；`CLIENT_RESOURCES` 资源包（贴图、模型、语言）加载路径未在本波次探针覆盖。
2. 配置仅验证 COMMON 档在专用服务端的读—写—落盘—回读；CLIENT/SERVER 档、`ModConfigEvent` 回调、配置同步与档位隔离未回归。
3. `run` 达到 `Done` 依赖环境预热；冷启动 worldgen 可能超出 75s 默认超时，此时 `run` 记 SKIP，`verify` 仍按日志内已出现的行判定（缺失即 FAIL，不伪造）。
4. 端口 25831 被其他 worktree 残留服务端占用；本波次记录跑在 25931，gate 可用 `TIER_A_PORT` 覆盖。未清理其他目录的残留进程。
5. `probe-mixin` 当前为失败态，Tier A gate 会在 `verify` 步以退出码 1 结束；这是预期行为，不是本波次回归。

## 4. 合并注意点（与 WS-P3 交集）

- `tools/conformance.py`：本波次为附加 `probeContracts` 字段与 `verify` 子命令；P3 整合 probe-mixin 输出时需复核 `report.json` 结构未被破坏（顶层 `tierA/tierB/matrix/run` 不变）。
- `probe-mixin/probe.json`：本波次未改；其期望串前缀与实际日志前缀的对齐、hook 标记断言建议由 P3 一并调整。
- `conformance/build/`、`build_verify_conf/` 为生成物，不入库；`report.json` 中留存的探针行与契约结果以本波次最后一次实跑为准。
- 未触碰：`tools/kernel_gate.sh`、kernel/selftest 源码、HANDOVER、重构落地报告及其他共享文档。

## 5. 整合后复核（round6 集成分支，2026-12-19）

- 与 WS-F（netty 类路径/@argfile）、WS-P3（probe-mixin 修复 + [probe-mixin] 运行期证据）合并后修了 _probe_expected_lines：xpectedRuntimeLog 支持字符串、列表或  /  拼接摘要（probe-capability / probe-network 的元数据形态）。
- 重跑 python tools/conformance.py build → un --timeout 120 --port 25931 → erify → eport：compiled=8 skipped=0，un: pass (ok)、Done (4.828s)、ailureLines=[]，**erify: pass=8 skip=0 fail=0 total=8**（上文 §2.4 的 7 PASS / 1 FAIL 为 WS-G 分支当时状态，probe-mixin 已由 WS-P3 修复）。
- 	ools/tier_a_gate.sh 在整合树复跑 **EXIT=0**，全链路通过且无残留进程。