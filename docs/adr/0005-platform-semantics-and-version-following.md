# ADR-0005：平台语义差异建模与版本跟随策略

- 状态：已接受（2026-12-19，P5）
- 适用范围：`src/main/java/dev/puzzle/adapter/**`、`dev.puzzle.platform.**`、`forge-shim/`、`neoforge-shim/`、`fabric-api-shim/`；内核 `dev.puzzle.kernel.spi.PlatformAdapter`
- 依据：《Forge 块路线纠正与重构方案》§5 P5、§6 G1–G5；[ADR-0001](0001-kernel-invariants.md) 六条不变量；[ADR-0003](0003-platform-forge-family.md)、[ADR-0004](0004-forge-family-dispatch-and-access.md)
- 关联：[ADR-0002](0002-mixin-engine.md) 上游 Mixin / MixinExtras 版本升级预案

## 1. 背景

P5 阶段需要把"平台语义差异"和"版本跟随规则"写成可审计的决策记录，供后续 P3 真实注入差分、P4 Forge/NeoForge 适配器重建、Tier B 真实 mod 回归对照。本文不新增运行时行为；它把 ADR-0001 §"平台语义差异"表展开为可核对的条目，并固定版本跟随策略。

## 2. 六条不变量（引用 ADR-0001，本轮不放宽）

| # | 不变量 | 在平台适配中的含义 |
|---|---|---|
| I1 | 内核不含任何平台/原版类型 | 适配器是唯一允许引用 `net.minecraftforge.*` / `net.neoforged.*` / `net.fabricmc.*` / `dev.architectury.*` / `net.minecraft.*` 的层；内核 SPI 只暴露平台中立接口（`PlatformAdapter`、`RegistryMode`、`TransformStage`） |
| I2 | 对原版类的修改只发生在 `TransformPipeline` 内；`defineClass` 只在 `GameClassLoader` | 平台规则以 `ClassTransformer` 声明 `stage/priority/owner` 接入，禁止适配器自行类加载或改写字节 |
| I3 | 映射逻辑只存在于 kernel-mapping；适配器只声明命名空间与重映射规则 | 适配器不内置 Yarn/intermediary→Mojmap 翻译算法；命名空间与规则描述经 SPI 上交 |
| I4 | 内核只发内核生命周期事件；平台事件总线由适配器自行实现，禁止一元总线硬映射 | Forge game bus / mod bus 与 Fabric API 回调各自建模，不把一种总线的事件名硬映射到另一种 |
| I5 | 同一输入两次变换字节一致、可重放、可 dump | 平台 transformer 必须幂等；归因/缓存键含平台与管线快照哈希 |
| I6 | 兼容性结论只认真实 mod 启动回归 + 链接审计，不认"API 类都在" | 平台适配是否成立以 Tier B 真实 mod 矩阵与 `linkage-report.json` 为准，shim 类齐全不计为通过 |

任何与上表冲突的"快捷适配"（一元总线、内核引用平台类型、适配器自行 defineClass）都视为违规，按 G1 边界门禁拒绝。

## 3. 平台语义差异表（分开建模，不做硬映射）

下表逐项列出内核、Forge、NeoForge、Fabric 在同一语义上的差异；适配器按列实现，跨列只经 SPI 中性接口交互。

| 语义 | 内核（中立） | Forge | NeoForge | Fabric |
|---|---|---|---|---|
| 元数据描述符 | `puzzle.mod.json`（内部） | `META-INF/mods.toml`（`modLoader="javafml"`，`loaderVersion="[52,)"`） | `META-INF/neoforge.mods.toml`（loader line `21.1.x`） | `fabric.mod.json`（id/name/version/entrypoints/depends） |
| 模组入口/构造 | 内核入口点调度；`ModInfo`/`ModAdapter` 中性视图 | `@Mod` 注解类，构造器订阅总线 | `@Mod` 注解类，构造器订阅总线 | 入口点按 `main` / `client` / `server` 顺序实例化 |
| 生命周期事件 | 内核阶段事件（Bootstrap/Load 窗口） | FML 阶段 → mod bus 生命周期事件 | NeoForge 生命周期事件 → mod bus | 入口点回调 + Fabric API 生命周期回调 |
| 玩法/交互事件 | 不发 | game bus：优先级、可取消、可有返回值 | game bus：优先级、可取消、可有返回值 | Fabric API 回调：各回调独立语义，无统一优先级/可取消模型 |
| 注册时机 | `RegistryService` 窗口 + 冻结（STAGED/EAGER 由 SPI 声明） | STAGED：`RegisterEvent` / `DeferredRegister` / `RegistryObject`，事件批量落地后冻结 | STAGED：`DeferredRegister` / `RegistryObject`，事件批量落地后冻结 | EAGER：入口点窗口内即时注册 |
| 能力/附件 | `AttachmentService` 抽象（中性） | Capability + `RegisterCapabilitiesEvent` | Capability / AttachmentType + 注册事件 | Component / Attachment（Fabric API 若实现） |
| 访问放宽 | AccessWidener（内核 ACCESS 阶段） | Forge Access Transformer（`accesstransformer.cfg`，家族 ACCESS 阶段 transformer） | NeoForge AT（bundled AT 资源 + 额外 AT 文件属性） | Access Widener（fabric.mod.json 声明） |
| 网络 | ChannelService（中性通道） | `SimpleChannel` / payload registrar | payload registrar / NeoForge payloads | Networking API（`PayloadTypeRegistry` / `ServerPlayNetworking` / `ClientPlayNetworking`） |
| Mixin | 上游 vendored Mixin 0.8.7 + MixinExtras 0.4.1，经内核 MIXIN 阶段注入 | Mixin 配置经 loader 环境注册；访问器/调用器由上游生成 | 同 Forge 侧环境 | Mixin 配置 + refmap；Puzzle 运行 Mojmap，refmap 运行时剥离，选择器静态改写 |
| 依赖声明 | `depends` 视图（中性） | mods.toml `[[dependencies.<modid>]]`：mandatory/versionRange/side | neoforge.mods.toml 依赖段 | fabric.mod.json `depends`/`recommends` |
| 侧目标 | `puzzle.side`（client/server，默认 server） | `side` 字段（BOTH/CLIENT），服务端跳过 client-only | 同 Forge 侧 | 入口点 `client` 仅客户端加载 |

### 3.1 建模约束

1. **不硬映射总线**：Forge/NeoForge game bus 与 Fabric API 回调之间不做事件名一对一对齐；需要跨平台语义时，在内核层定义中性生命周期/交互事件，由适配器各自扇出（I4）。
2. **注册模式不串档**：STAGED 平台（Forge/NeoForge）条目先暂存、事件窗口批量落地；EAGER 平台（Fabric/Native）入口点内即时注册。适配器不得把 STAGED 暂存表当 EAGER 注册表直接取用。
3. **AT 与 AW 分轨**：Forge-family AT 经家族 ACCESS transformer（opt-in）应用；AW 走内核 ACCESS 阶段。两者规则键都是 Mojmap 名称，不互相翻译。
4. **元数据各自解析**：描述符解析归适配器；内核只认 `ModInfo` 中性视图。

## 4. 版本跟随策略

### 4.1 目标游戏版本

- 当前唯一跟随目标：**Minecraft 1.21.1**（NeoForge 21.1.x 线）。版本 JSON 由 `PUZZLE_VERSION_JSON` / `PUZZLE_META` 提供，适配器与流水线按该版本的映射与类签名工作。
- 不主动向下兼容 1.20.x/1.19.x；旧版本模组的类签名缺口按外部不兼容记录（I6），不为其回填兼容层。
- 升版本（如 1.21.2+）属于独立变更：先换版本 JSON 与映射集，过 G2 内核自测 + 链接审计，再跑 Tier A 探针与 Tier B 真实模组矩阵，不在旧版本分支上夹带新平台规则。

### 4.2 上游 Mixin / MixinExtras 版本

- 现状：vendored `libs/sponge-mixin-0.8.7.jar`（Manifest `0.17.3+mixin.0.8.7`，JDK 21，`CompatibilityLevel` 覆盖到 JAVA_25）、`libs/mixinextras-fabric-0.4.1.jar`（见 ADR-0002 §1）。
- 跟随规则：上游版本对齐 NeoForge/Fabric 现行分支；当 1.21.1 模组在 0.8.7 上出现注入点大面积失效、class file 65+ 特性校验失败，按 ADR-0002 §2 结论**升级上游 Mixin 版本**，不回退自研引擎扩张。
- 升级门：G4 差分测试（上游 vs 自研逐类字节/行为对比）通过前，生产接线不切换；升级后必须重跑 G2 内核自测、边界门禁（G1）与 Tier B 矩阵。

### 4.3 平台/loader 版本线

- Forge 线：`52.x`（1.21.1）；NeoForge 线：`21.1.x`；两条线由家族 profile 各自声明，不共用 descriptor 或版本范围（ADR-0004 §3.2）。
- Fabric 线以 `fabric.mod.json` 声明为准；Fabric loader API 缺口按探针记录，不伪造容器/入口点。
- 平台 profile 默认不注册（`puzzle.platform.family.profiles` 缺省 false）；显式 opt-in 后才进入适配器视图，不改变既有启动链路。

### 4.4 版本跟随的验收门槛（对齐方案 §6）

| 门 | 内容 | 本轮状态 |
|---|---|---|
| G1 边界 | I1/I2 边界扫描零违规 | `tools/check_boundaries.py` PASS |
| G2 内核自测 | 管线/补丁规则/映射/家族 profile 自测全绿 | `tools/kernel_gate.sh` 四套件全绿（见本轮落地报告） |
| G3 Tier A 探针 | AT / 能力 / 生命周期 / 注册 / 资源 / 链接 / Mixin / 网络探针 | `conformance/tier-a/`，结果见 `conformance/matrix-report.json` |
| G4 Tier B 真实模组 | 真实 1.21.1 mod 启动回归矩阵 | `docs/round6/tier-b-report.md`；缺口与归因如实记录 |
| G5 链接审计 | `LinkageAuditor` 产出链接报告 | `conformance/build/linkage-report.json` |

## 5. 后果

- 新增平台语义支持时，先在 §3 表定位差异列，再在对应适配器实现；内核不出现平台类型（I1）。
- 版本升级、上游 Mixin 升级、新平台 profile 三类变更都必须回到 §4.4 门槛逐项过，不接受"API 类齐全"作为通过依据（I6）。
- 本文与 ADR-0001–0004 冲突时，以不变量（I1–I6）为准；平台语义条目随探针实测结果更新，不凭推断补表。
