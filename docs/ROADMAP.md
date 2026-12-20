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
- [x] Capability / 附件 NBT、能量 `IEnergyStorage`、网络 payload handler 协议 / 配置同步自测、`FluidUtil` 容器子集、`ItemStackHandler` NBT 快照、Bookshelf 21.1.60 service/registry/ingredient 形状、Architectury 13.x starter、`ClientOnlyClassGuard` 客户端专属入口跳过（W2-2 / W2-13b / W2-15 / W3-3 / W2-16；证据见 `docs/longtail/`）
- [x] 事件结果（`Event.getResult`）与可取消语义：`@HasResult` 内嵌注解 + 父类链识别已落地，不可取消事件抛 `UnsupportedOperationException`、MONITOR 后取消抛 `IllegalStateException` 已镜像；交互事件触发改由上游 `EventBridgeRules` 5 条声明式规则承载（旧 4 个 compat 类已删）
- [ ] 能力 / 网络 / 流体 / 物品处理完整语义：真实 MC Netty 管道、收件人路由、登录握手、世界级流体查询、玩家背包 ITEM_HANDLER、能量持久化/同步、Architectury 事件总线/网络入站/注册回放仍缺（详见 `docs/FORGE_COMPAT.md` §7.4–§7.5）
- [x] 离屏客户端验收：6 个真实 Forge 模组（Mouse Tweaks 2.26 / GuiScaleKeys 1.0.0.1 / TagTooltips 1.2.0 / MacroKeybinds 1.3.1 / DayCount 1.6.2 / CoordinatesDisplay 13.2.0 + BoxLib 14.4.2）全部构造、注册按键到标题界面；`RenderGuiOverlayEvent` / `RenderLevelStageEvent` 去桩（W0-1）
- [x] Tier B 专用服务端 23 样本矩阵 round10→round12：最终 `entered_world` 23/23，success 17 / skipped 6 / failed 0（`conformance/matrix-report.json` 的 `tier_b_round12_forge`）
- [ ] 验收（下一阶段）：真实玩家进服后可交互；进服场景事件（玩家 tick / 交互 / 方块放置 / 创造标签页刷新）实测

## M5 — 客户端与性能

- [ ] 客户端启动验证（资源索引、natives、窗口）
- [ ] 类索引与重映射的增量缓存
- [ ] 启动耗时预算：< 150 ms（不含 JVM 与游戏自身）
- [ ] 崩溃报告标注"哪个模组的哪一步"

## 明确不做

- 让一个适配器同时兼容三个生态的 API（必然互相污染）
- 修改用户的 mods 目录或原版 jar（只写 `.puzzle/` 缓存）


---

## 状态（2026-12-18，0.1.0）

| 里程碑 | 状态 |
|---|---|
| M0 内核（安装解析、去混淆、类加载、适配器、PulMod 原生格式） | ✅ |
| M1 Mixin（原生 + Fabric，含 refmap 改写） | ✅ |
| M2 Fabric：loader / 入口点 / lifecycle 事件 / 网络注册 | ✅（payload 真连接收发、主线程队列、版本表达式，PR #15；loader 扩展见 `docs/LOADER_FEATURES.md`） |
| M2 Fabric：内嵌 jar（JiJ） | ✅ |
| M2 Fabric：registry | ✅（初始化移入 bootstrap 窗口） |
| M2 Fabric：渲染 / 按键模块 | ◐（keybinding 已有；`client/rendering/v1` 未建） |
| M3 NeoForge：`@Mod` / 事件总线 / DeferredRegister | ✅ |
| M3 NeoForge：数据组件、网络 payload、能力 | ◐（Fabric/NeoForge payload 真连接收发与版本表达式已接；数据组件/能力覆盖仍缺） |
| M4 Forge：`mods.toml` / `@Mod` / 事件总线 / DeferredRegister / RegisterEvent / FML 生命周期 | ✅（Forge 长尾 W2-9b 补 EventBus 语义，28 断言） |
| M4 Forge：Config（`ForgeConfigSpec` + TOML + `ModConfigEvent`） | ✅（六模组离屏矩阵，PR #4） |
| M4 Forge：Capability / 网络 / 流体 / 物品处理 | ◐（Forge-only 子集已落地：附件/能量/`FluidUtil` 容器/`ItemStackHandler`/payload handler/配置同步；完整语义缺口见 `docs/FORGE_COMPAT.md` §7.4） |
| M4 Forge：真实样本矩阵 | ✅ 专用服务端 Tier B round12 23/23 进世界（success 17 / skipped 6 / failed 0）；`◐` 真实玩家进服交互 / 客户端渲染 / 真实 Netty 未覆盖 |
| 客户端启动 | ✅（macOS arm64，到主菜单；Windows x64 离屏到标题界面；上游新增早期加载窗与 `reference_check.py world` 场景） |
| 内嵌 jar / access widener | ✅（JiJ + AW/ClassTweaker 头/`transitive-*` + AT SRG→Mojmap；classtweaker `inject-interface`/`extend-enum` 仍缺） |

---

## 2026-12-20 最终状态（PR 分支 `longtail/forge` 合并 `upstream/main` @ `266b771`）

- **分支/验证**：`longtail/forge` 从 `693e7c1` 合并 `upstream/main` @ `266b771`（含 PR #15）；`git diff upstream/main..HEAD` 仅 191 个 Forge 长尾块文件；合并树门禁 `./build.sh` EXIT 0、`./tools/kernel_gate.sh` **1011 checks / 0 failed**、conformance **9/9 PASS**（含 `probe-eventbridge`）、`./pdt issues --fail-on P0` EXIT 0、`./pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）。
- **Tier B 最终矩阵**：`conformance/matrix-report.json` 的 `tier_b_round12_forge`：`entered_world` 23/23，success 17，skipped 6，failed 0（仅专用服务端，无玩家进服交互；样本名单见 `docs/FORGE_COMPAT.md` §7.6）。
- **加载器 17 项扩展机制（最新判定，详见 `docs/LOADER_FEATURES.md`）**：**12 已有/等价、4 半有、1 没有（不建议 1:1）**。半有：ClassTweaker（缺 `inject-interface`/`extend-enum`）、NeoSPI（缺 locator/`ITransformationService`）、Interface Injection（依赖 Mixin implements，ClassTweaker 指令缺）、Extensible Enum（仅 NeoForge `enumextensions.json`）；没有：MCML SPI（Puzzle 用 `Launch→Bootstrap` + `AsmTransformer`/`ICoreMod` 桥替代）。
- **残余缺口**：真实玩家进服交互与客户端渲染运行期覆盖；Forge `SimpleChannel` 真实 MC Netty 完整管线 / 收件人路由 / 登录握手；Architectury starter 之外的桥接；Bookshelf `Ingredient` 仅表面建模；能量无持久化/同步；`FluidUtil` 无世界查询与桶音效；`ItemStackHandler` 仅 standalone NBT（详见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24.4）。
