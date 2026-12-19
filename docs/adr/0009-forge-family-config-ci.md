# ADR-0009：Forge 系数据包 / 资源包回读、配置规范接入与 Tier A 契约入 CI（P4 阶段 G）

- 状态：已接受（2026-12-19，P4 阶段 G）
- 适用范围：`conformance/tier-a/probe-resource/**`、`tools/conformance.py`、`tools/tier_a_gate.sh`、`conformance/report.json`（附加字段）
- 依据：《Forge 块路线纠正与重构方案》§3.5 / §4.1 / §6；[ADR-0003](0003-platform-forge-family.md) §3 阶段 G；[ADR-0004](0004-forge-family-dispatch-and-access.md) 配置档包
- 前置：ADR-0003 的 Forge/NeoForge shim 骨架、`ForgeConfigRegistry` 与 `ForgeConfigSpec` 实现

## 1. 背景

ADR-0003 阶段 G 要求落地三项外围契约：数据包 / 资源包加载、配置规范接入，并由 `probe-resource` 探针承载。阶段 G 启动前：

- `probe-resource` 仅为骨架：构造打印一行，引用 vanilla `PackType` / `ResourceLocation` 形状，jar 内没有真实数据包条目，也没有资源回读证据。
- 配置侧 `ForgeConfigSpec` 与 `ForgeConfigRegistry` 已存在，但 Tier A 探针未注册配置、未在专用服务端验证 TOML 的真实读取 / 写入 / 落盘。
- Tier A 探针契约未纳入 CI：`report.json` 只汇总 `probeLines` / `failureLines`，缺少逐探针期望断言；`run` 退出码对环境跳过保持宽松，没有独立的契约校验入口。

## 2. 决策

### 2.1 数据包条目布局与回读

- 探针 jar 内按 Minecraft 数据包真实布局放置条目：`data/<namespace>/<path>`（本探针为 `data/probe-resource/probe.json`）。
- 构造期经探针自身类加载器资源流（`getResourceAsStream`）回读条目，打印命名空间、内容 id、字节数与路径，供契约断言核对条目在打包后未丢失。
- **边界**：当前 lane 尚未桥接 vanilla `ReloadableServerResources` / 数据包重载监听；回读路径是 jar 内类加载器资源路径，不等于服务端资源重载后经 `ResourceManager` 定位。该桥接作为后续缺口，不在本 ADR 宣称完成。

### 2.2 ForgeConfigSpec 真实加载 / 读写 TOML

- 探针注册一条 COMMON `ForgeConfigSpec`（布尔 + 区间整数），由 `ModLoadingContext.registerConfig` 登记。
- 加载时机沿用既有 registry：`ForgeConfigRegistry.loadAll()` 在 `FMLCommonSetupEvent` 前经 NightConfig 读取 `config/<fileName>`、`correct()` 纠偏补默认、`acceptConfig()` 挂到 spec 并保存落盘。
- common-setup 监听器读取实时值；执行一次 `set` → `spec.save()` → 清缓存回读，验证 TOML 往返写落盘可读。
- 客户端档（CLIENT）、服务端档（SERVER）、`ModConfigEvent` 配置回调与档位隔离不在本波次回归范围。

### 2.3 Tier A 契约断言外置到 probe.json

- 每个探针的期望串由其 `probe.json` 声明：基线 `expectedRuntimeLog`，补充 `expectedLines`（资源回读标记、配置往返证据等）；未声明时退化为 `[<id>]` 前缀存在性检查。
- `conformance.py` 新增评估逻辑，逐探针给出状态：
  - `pass`：全部期望串在运行日志命中；
  - `missing`：探针编译通过但存在缺失期望串；
  - `skipped`：探针编译被跳过（缺失符号 / 无源），不计失败。
- 结果以**附加字段** `probeContracts` 写入 run 记录与 `report.json`；原有 `probeLines` / `failureLines` / `tierA` / `run` 键保持不变，向后兼容。

### 2.4 verify 子命令与 Tier A gate

- 新增 `verify` 子命令：读取 `report.json` 与运行日志，逐探针打印 PASS/FAIL/SKIP；存在 `missing` 时退出码 1。`run` 维持宽松退出码，环境跳过记 SKIP，不伪造 PASS。
- 新增 `tools/tier_a_gate.sh` 编排：`build` → `run --timeout`（`TIER_A_PORT` / `TIER_A_TIMEOUT` 可覆盖）→ `verify` → `report`；JDK 21 与 Python 经 `tools/shell/portable.sh` 解析。
- 显式约束：不修改 `tools/kernel_gate.sh`，不触碰共享 kernel selftest；内核门禁回归由既有 gate 负责。

## 3. 验证

本 worktree（Windows + Git Bash，JDK 21.0.9）实跑结果：

- 内核门禁 `./tools/kernel_gate.sh` 退出码 0：boundaries violations=0（advisories=13）；kernel-pipeline 36/0；patch-rules 35/0；kernel-mapping 44/0；platform-forge-family 160/0。
- Conformance `build` 退出码 0：`compiled=8 skipped=0`；`probe-resource.jar` 含 `data/probe-resource/probe.json`。
- 专用服务端 `run --timeout 120 --port 25931` 退出码 0，`Done (7.123s)!`，`server started` 已投递。
- 配置证据（冷启动 TOML 不存在）：`loaded Forge config probe-resource-common.toml (COMMON, corrections=2)` → `config enabled=true ticksPerSecond=20` → `config roundtrip ticksPerSecond=21`；落盘 TOML 为 `enabled = true`、`ticksPerSecond = 21`。
- 契约 `verify`：`pass=7 skip=0 fail=1 total=8`；唯一失败为 `probe-mixin`（hook 未出现，按实记录，未谎报）。`report` 退出码 0，`probeContracts` 已并入报告。

## 4. 风险

- **回读路径风险**：类加载器资源回读不等于真实数据包重载；在 ResourceManager / 重载监听桥接落地前，不能对外宣称资源包链路打通。后续若误把该探针当作资源包回归门禁，可能掩盖桥接缺口。
- **配置覆盖不全**：仅 COMMON 档在服务端验证；客户端侧读写、配置事件回调、档位隔离与服务端 ↔ 客户端配置同步未覆盖，存在 API 形状漂移未被发现的风险。
- **gate 红灯风险**：`probe-mixin` 当前为失败态，Tier A gate 会在 `verify` 步退出 1；不得为转绿而放宽契约或把失败探针标为 skipped。
- **报告结构交集**：`probeContracts` 为附加字段；与 WS-P3 整合 probe-mixin 输出时需复核 `report.json` 顶层结构与既有消费方未被破坏。

## 5. 遗留（未在本 ADR 关闭）

1. 桥接 vanilla `ReloadableServerResources` / 数据包重载监听，资源条目改由服务端 `ResourceManager` 按 `ResourceLocation` 定位；补 CLIENT_RESOURCES 资源包（贴图 / 模型 / 语言）探针。
2. 扩展配置回归：CLIENT / SERVER 档、`ModConfigEvent` 回调、档位隔离与配置同步；补齐配置项注释、取值校验与默认值纠偏的对照断言。
3. 待 WS-P3 修复 `probe-mixin` 后，对齐其 `probe.json` 期望前缀与 tickServer hook 标记断言，复核 `verify` 全绿。
4. 冷启动 worldgen 超时与端口占用的环境稳定性：gate 预留 `TIER_A_TIMEOUT` / `TIER_A_PORT`，后续可固化独立端口与预热策略。
