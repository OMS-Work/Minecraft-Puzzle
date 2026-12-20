# 路线图

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

## M0 — 内核（已完成）

- [x] 安装解析、去混淆、签名剥离、内容寻址缓存
- [x] 双进程启动与可靠工作目录
- [x] 精确集合的子优先类加载器
- [x] 适配器 SPI + 并行发现 + 失败隔离
- [x] 原生格式 PulMod：`.PulMod` 归档 + `puzzle.mod.json` 元数据
- [x] 服务端实测到 `Done`

## M1 — Mixin（最高优先级）

没有 mixin，绝大多数真实模组只是"被加载"而不会真正生效。

- [ ] 在游戏主类之前启动 SpongePowered Mixin，接管类提供者
- [ ] 模组元数据支持 `mixins` 列表（三个生态的字段都要映射到统一表示）
- [ ] Fabric 侧：解析 refmap，把 Yarn 名注解改写成 Mojmap（旧原型 `PolyLoader` 里已有可复用的实现）
- [ ] Access widener → access transformer
- [ ] 验收：一个 `@Inject` 模组能改到原版方法

## M2 — Fabric API 层

- [ ] `net.fabricmc.loader.api` 补全（`ModContainer` / `ModMetadata` / `MappingResolver`）
- [ ] 模块优先级：lifecycle-events → registry-sync → networking → rendering → key-binding
- [ ] 事件桥接到 Minecraft Puzzle 自己的 `EventBus`（而不是直接暴露 MC 内部）
- [ ] 验收：AppleSkin 这类依赖少量 API 的模组能完整初始化

## M3 — NeoForge API 层

- [ ] `net.neoforged.bus.api` 事件总线
- [ ] `DeferredRegister` + 注册事件
- [ ] 数据组件 / Capability 替代
- [ ] 网络 payload 注册
- [ ] 验收：一个只做注册与事件的 NeoForge 模组能加载

## M4 — Forge API 层

在 M3 的基础上处理 Forge 的补丁差异与 SRG 历史问题。工作量最大、优先级最低。

- [x] Forge 50+（1.20.6 起）运行时即用 Mojmap：1.21.1 Forge 模组**无需重映射**，只需元数据翻译 + shim
- [x] `mods.toml` 解析（javafml / `[[mods]]` / `[[dependencies.x]]` / `[[mixins]]`）+ `@Mod` / `@Mod.EventBusSubscriber` / `@OnlyIn` 扫描
- [x] `net.minecraftforge.eventbus.api` 事件总线（`IEventBus` / `EventBus` / `@SubscribeEvent` / `addListener(Consumer)` 用 TypeResolver 还原事件类型）
- [x] 每模组事件总线（`FMLJavaModLoadingContext` / `ModList` / `ModContainer`）+ 共享游戏总线 `MinecraftForge.EVENT_BUS`
- [x] `DeferredRegister` / `RegistryObject` / `ForgeRegistries` + `RegisterEvent` 驱动
- [x] FML 生命周期事件（`FMLCommonSetupEvent` / `FMLClientSetupEvent` / `FMLDedicatedServerSetupEvent` / `InterModEnqueueEvent` / `InterModProcessEvent` / `FMLLoadCompleteEvent`）
- [x] 服务器生命周期事件（`ServerAboutToStart` / `ServerStarting` / `ServerStarted` / `ServerStopping` / `ServerStopped`）桥接到 `MinecraftForge.EVENT_BUS`
- [x] 配置层：`ForgeConfigSpec` + TOML + `ModConfigEvent`（DayCount 配置 `daycount-client.toml` 实测读取并触发事件）
- [x] Forge-only 长尾子集（API 层，3 轮集成后）：
  - **能力 / 物品 / 流体**：`CapabilityAttachBridge` + 能力附件持久化/loopback 同步、`ForgeCapabilities.ENERGY`（`EnergyStorage`/`EmptyEnergyStorage` + IntTag NBT）、`FluidUtil` 容器↔tank 子集与 `getFilledBucket` 水/熔岩映射、`ItemStackHandler` 槽位 NBT 快照回填
  - **网络**：family payload handler 协议（`SimplePacket`/`PayloadHandlerProtocol`/`PayloadHandlerFlow`）、`addMain` 入站排队、`NetworkProtocol.buildPacket` 两重载、跨端频道握手 + `VersionTest`、本地 TCP loopback 往返自测（**真实 MC Netty 连接、RawPayload 接收侧 codec、收件人路由仍未接**）
  - **事件 / 生命周期**：`EventBus.shutdown()/start()`/`BusBuilder.startShutdown`、`checkTypesOnDispatch`/`markerType`、异常处理器真实参数、派发快照、`@Cancelable` 父类链识别；`EventBusEngine` 插件式装配未建
  - **真实样本驱动**：`Bookshelf 21.1.60` service/registry/ingredient 形状、`Architectury 13.x` starter slice、`ClientOnlyClassGuard` 失败链归因 + `ForgeLoaderSupport` 客户端专属入口跳过、`BoxLib` 配置目录服务端回退
- [ ] Capability / 网络 / 流体 / 数据组件的完整语义：世界/方块实体流体查询（`getFluidHandler(Level, BlockPos, Direction)`、`tryPickUpFluid`/`tryPlaceFluid`）、桶音效、真实 MC Netty 连接与收件人路由（`PacketDistributor` PLAYER/ALL/EXCEPT/TRACKING/CHUNK/DIMENSION）、能量存档/网络同步
- [ ] 事件结果（`Event.getResult`）与可取消语义：`@HasResult` 内嵌注解 + 父类链识别已落地，不可取消事件抛 `UnsupportedOperationException`、MONITOR 后取消抛 `IllegalStateException` 已镜像；DENY/ALLOW 跨监听器合并裁决仍待补；交互事件 `cancellationResult` 三态映射按决策固定 `FAIL`，仅在有真实模组依赖自定义取消结果时再补
- [x] 离屏客户端验收：6 个真实 Forge 模组（Mouse Tweaks 2.26 / GuiScaleKeys 1.0.0.1 / TagTooltips 1.2.0 / MacroKeybinds 1.3.1 / DayCount 1.6.2 / CoordinatesDisplay 13.2.0 + BoxLib 14.4.2）全部构造、注册按键到标题界面
- [x] 专用服务端 Tier B 23 样本矩阵（round10 → round12 两轮刷新）：最终 `entered_world` / `success` / `skipped` / `failed` 实数见 `conformance/matrix-report.json` 的 `tier_b_round12_forge` 与 `docs/FORGE_COMPAT.md` §7.6
- [ ] 验收（下一阶段）：真实模组进服后可交互；进服场景事件（玩家 tick / 交互 / 方块放置 / 创造标签页刷新）实测；客户端 `world` 场景（非 Forge 主线，当前隔离在 `longtail/non-forge` PR #15）

## M5 — 客户端与性能

- [ ] 客户端启动验证（资源索引、natives、窗口）
- [ ] 类索引与重映射的增量缓存
- [ ] 启动耗时预算：< 150 ms（不含 JVM 与游戏自身）
- [ ] 崩溃报告标注"哪个模组的哪一步"

## 扩展机制缺口（2026-12-19 对照，详见 `docs/LOADER_FEATURES.md`；2026-12-20 最终复核无变化）

按 `26c91ab`（round8 汇总）逐条核对 Fabric / Quilt / Forge / NeoForge / ModLauncher / Mixin 的 17 项扩展机制：7 条已有/等价、3 条半有、7 条没有（其中 GamePatch 已等价、MCML SPI 不必 1:1）。Forge-only 长尾收尾（能量/FluidUtil/Bookshelf/Architectury/EventBus/网络/客户端入口守卫）没有改变这 17 项机制判定；非 Forge 的 L0/L3/L1 生成器与声明式事件桥隔离在 `longtail/non-forge` PR #15，不并入本分支。待补：

- [ ] ClassTweaker 新格式：`classtweaker` 文件头 + `transitive-*` 前缀 + `inject-interface` + `extend-enum`（连带 AW `transitive-*`、Interface Injection、Extensible Enum 的 Fabric 写法）
- [ ] AccessTransformer 的 SRG→Mojmap 映射（真实 Forge 模组 AT 目前按 Mojmap 名直接匹配会空转）
- [ ] 对外 ASMTransformer / coremod SPI（`dev.puzzle.api.ClassTransformer` + TransformPipeline PATCH 阶段）；NeoSPI `ICoreMod` / locator 适配
- [ ] `preLaunch` 入口点派发 + native `Loader` 的 `getEntrypoints(key, type)` API
- [ ] LanguageAdapter（`fabric.mod.json` 的 `languageAdapter` / `{adapter, value}` 入口点）
- [ ] 早期加载画面（Bootstrap 阶段独立进度窗；headless / 离屏跳过）
- [ ] 收尾：JarJar `${file.jarVersion}` / nested 路径验证；`EnumExtensionLoader` 覆盖 Fabric `extend-enum`

## 长尾兼容攻坚（API 长尾 / 网络 / 客户端，详见 `docs/LONGTAIL_PLAN.md`）

机制层补完后，决定冷门独立模组能否真正跑起来的瓶颈转移到三条线（第四层「版本」＝只支持 1.21.1，另计）。按 L0 → L1 → L2 → L3 顺序推进：

> **2026-12-20 口径**：以下 L0–L3 是完整长尾方案；按「非 Forge 越少越好」决策，本 Forge 分支只交付 **Forge-only 子集**（网络 payload handler/主线程/`buildPacket`/握手自测、Forge 事件与能力/流体/物品处理、Bookshelf/Architectury、客户端专属入口跳过与 BoxLib 回退、EventBus 语义、Tier B 23 样本复测），已在上面 M4 勾选；L0 账本、L3 形状生成器/声明式事件桥、L1 通用/其他生态网络、L2 客户端 `world` 场景在 `longtail/non-forge` PR #15，**不并入本分支**。

**L0 — API 长尾（账本驱动，替代报错驱动）**

- [ ] 缺口账本：`compat_scan.py` / `pdt missing --json` / `LinkageAuditMain` 扫样本库，按「命中样本数 × 调用次数」排序并分四类（纯形状 / 要语义 / 要行为桥 / 要渲染）
- [ ] `tools/gen_shims.py`：从 Forge / NeoForge / Fabric API 官方 jar 抽签名，批量生成 stub 到 `*-shim/src-gen/`；每个 stub 登记 `@PuzzleStub`，被调时诊断打点（禁止静默 no-op）
- [ ] 语义层声明式化：`PatchRules` 扩 `EventBridgeRule`，新事件族 = 一条规则 + 一个 conformance probe
- [ ] Tier B 样本 18 → 100–300（按下载量分层、三生态 × 客户端/服务端分层、带前置库样本单列）；失败自动归因回流账本

**L1 — 网络（把 `ChannelService` 接到真实 MC 连接，`docs/round8/f-network.md` §5）**

- [ ] 入站接入：`ClientPayloadBridge.handle` / `ServerPayloadBridge.handle` 补第三路 Forge `SimpleChannel`，统一经 `ChannelService` 分派（现只接 Fabric + NeoForge payload）
- [ ] 主线程切回：handler 一律 `server.execute(...)` / `client.execute(...)`（`MainThreadPayloadHandler` 真落到主线程 + 自测）
- [ ] 发送侧收口 + `PacketDistributor` 收件人路由（PLAYER / ALL / EXCEPT / TRACKING / CHUNK / DIMENSION）
- [ ] `ProtocolVersion` 接进真实登录/配置阶段握手 + 区间版本表达式
- [ ] 验收：`reference_check.py` 的 `network` 场景改为「专用服务端 + 离屏客户端真 join」，三生态 C2S→S2C 往返 + 版本不匹配用例

**L2 — 客户端（从「到标题屏」到「进世界 + 交互」）**

- [ ] `reference_check.py` 新增 `world` 场景：真 join → `joined the game` → 脚本化动作 → 日志断言 + `ImageDiff` 黄金图
- [ ] §7.1 未验证事件（PlayerTick / EntityPlace / 创造标签页刷新 / Chat HUD 偏移 / `ScreenEvent.Opening` 真屏替换 / `enqueueWork` 排空）进 `world` 场景断言
- [ ] `fabric-api-shim` 补 `client/rendering/v1` 最小集（HudRenderCallback / WorldRenderEvents / ScreenEvents / ColorProviderRegistry）
- [ ] NeoForge / Forge 渲染事件接真实触发点（Forge `RenderGuiOverlayEvent` / `RenderLevelStageEvent` 去桩）
- [ ] 离屏客户端遗留归因：`Controlling` mixin accessor `IllegalClassLoadError`、`dynamic-fps` 缺 `LoadingModList` shim；保留真窗口周级冒烟

**L3 — 自动化收口**

- [ ] 形状生成器 + 声明式事件桥 + probe 覆盖全量启用；top 50 缺口清空
- [ ] 样本三级指标（构造成功 / 进世界成功 / 探针通过）按轮记录；新样本失败 24h 内归因进账本

## 明确不做

- 让一个适配器同时兼容三个生态的 API（必然互相污染）
- 修改用户的 mods 目录或原版 jar（只写 `.puzzle/` 缓存）


---

## 状态（2026-12-20，0.1.0；Forge 长尾块收尾）

| 里程碑 | 状态 |
|---|---|
| M0 内核（安装解析、去混淆、类加载、适配器、PulMod 原生格式） | ✅ |
| M1 Mixin（原生 + Fabric，含 refmap 改写） | ✅ |
| M2 Fabric：loader / 入口点 / lifecycle 事件 / 网络注册 | ✅（网络为空实现） |
| M2 Fabric：内嵌 jar（JiJ） | ✅ |
| M2 Fabric：registry | ✅（初始化移入 bootstrap 窗口） |
| M2 Fabric：渲染 / 按键模块 | ❌（长尾客户端主线在 `longtail/non-forge` PR #15） |
| M3 NeoForge：`@Mod` / 事件总线 / DeferredRegister | ✅ |
| M3 NeoForge：数据组件、网络 payload、能力 | ❌ |
| M4 Forge：`mods.toml` / `@Mod` / 事件总线 / DeferredRegister / RegisterEvent / FML 生命周期 | ✅（最小闭环 M4.1） |
| M4 Forge：Config（`ForgeConfigSpec` + TOML + `ModConfigEvent`） | ✅（六模组离屏矩阵，PR #4；W2-16 补 side-aware config-sync socket 自测） |
| M4 Forge：Capability / 能量 / 流体容器子集 / ItemStackHandler NBT | ◐（Forge-only 子集落地并自测；世界级流体查询、桶音效、能量存档同步仍缺） |
| M4 Forge：网络 payload handler / 主线程 / `buildPacket` / 握手 | ◐（family + forge-shim 自测与 loopback TCP 往返 PASS；真实 MC Netty 连接、RawPayload codec、收件人路由仍缺） |
| M4 Forge：EventBus 语义余项 | ◐（shutdown/start、type guard、异常回调参数、派发快照、取消继承已补；EventBusEngine ASM 装配未建） |
| M4 Forge：长尾 API（Bookshelf 21.1.60 / Architectury 13.x starter） | ◐（Bookshelf 进世界成功；Architectury 仅 starter slice，事件总线桥接/网络入站/注册落地回调未接） |
| M4 Forge：Client-only 入口守卫 / BoxLib 配置目录回退 | ◐（`ClientOnlyClassGuard` 失败链归因；客户端专属入口安全跳过；`ClientUtils.getClient()` 真实实例未提供） |
| M4 Forge：专用服务端 Tier B 23 样本矩阵 | ✅（round12 最终实测见 `conformance/matrix-report.json` 与 `docs/FORGE_COMPAT.md` §7.6；无玩家进服交互） |
| M4 Forge：进服可交互验收 / 真实 Netty 联机 | ❌（缺口见 `docs/FORGE_COMPAT.md` §7） |
| 客户端启动 | ✅（macOS arm64，到主菜单；Windows x64 离屏到标题界面） |
| 内嵌 jar / access widener | ✅（AW v1/v2 + 两套嵌套 jar 已落地；`transitive-*` / `classtweaker` 新格式等待补项见 `docs/LOADER_FEATURES.md`） |
