# 兼容开关与系统属性清单

> 本文由源码 `System.getProperty(...)` / `Boolean.getBoolean(...)` 调用点逐项核对生成（P5 轮次）。
> 未在源码中读取的属性不在本表；属性名、默认值、涉及类均可通过 `grep` 复核。
> 默认值口径：`getProperty(name, "true")` 记 **true**；`getProperty(name, "false")` / `Boolean.getBoolean` 记 **false**；无默认参数记 **未设置（null）**。

## 1. 运行身份与路径（运行必需，保留）

| 属性 | 默认值 | 作用 | 涉及类 | 退役条件 |
|---|---|---|---|---|
| `puzzle.home` | `.` | Puzzle 安装目录定位：`puzzle.jar`、`libs/`、内部资源相对基准 | `launch/Launch.java`、`boot/Bootstrap.java`、`launch/MinecraftInstall.java`、`shim/FabricLoaderShim.java` | 不退役；启动器定位基准 |
| `puzzle.gameDir` | `.` | 游戏工作目录：配置、世界、`.puzzle` 缓存相对基准 | `forge-shim/.../fml/loading/FMLPaths.java`、`neoforge-shim/.../dev/architectury/platform/Platform.java`、`neoforge-shim/.../fml/config/ModConfig.java`、`neoforge-shim/.../fml/loading/FMLConfig.java`、`api/Puzzle.java`、`boot/Bootstrap.java`、`compat/GlitchCoreBridge.java` | 不退役；游戏目录基准 |
| `puzzle.side` | `server` | 逻辑侧：`client` / `server`；决定入口点、Mixins、总线与渲染钩子是否装配 | `adapter/forge/ForgeAdapter.java`、`adapter/fabric/FabricAdapter.java`、`kernel/TransformSide.java`、`forge-shim/.../fml/loading/FMLEnvironment.java`、`forge-shim/.../fml/DistExecutor.java`、`forge-shim/.../impl/ForgeEvents.java`、`forge-shim/.../fml/event/lifecycle/ForgeLifecycleDriver.java`、`forge-shim/.../impl/ForgeConfigRegistry.java`、`neoforge-shim/.../impl/NeoForgeLoaderSupport.java`、`neoforge-shim/.../fml/util/thread/EffectiveSide.java`、`neoforge-shim/.../fml/event/lifecycle/LifecycleEventDriver.java`、`shim/FabricLoaderShim.java`、`compat/GlitchCoreBridge.java` | 不退役；侧目标由启动参数决定 |
| `puzzle.platform` | `unknown` | 活跃平台标识（`fabric`/`forge`/`neoforge`/`puzzle`），写入变换上下文与缓存键 | `boot/GameClassLoader.java`、`kernel/spi/PlatformAdapters.java`、`kernel/TransformContext.java`、`kernel/TransformPipeline.java` | 不退役；平台身份基准 |
| `puzzle.mcVersion` | `1.21.1` | 当前跟随的游戏版本号 | `shim/FabricLoaderShim.java` | 不退役；版本跟随见 ADR-0005 §4 |
| `puzzle.meta` | 未设置 | 启动器元数据目录覆盖（版本 JSON / libraries / assets） | `launch/Launch.java` | 不退役；环境注入 |
| `puzzle.mappingsTiny` | `""` | 外部提供的 tiny 映射文件路径（Fabric 重映射 / AW 翻译） | `adapter/fabric/FabricMixinSupport.java`、`aw/FabricMappingIndex.java`、`boot/Bootstrap.java` | 映射迁出 kernel-mapping 后随适配器调整 |
| `puzzle.offscreen` | 未设置（关） | 置位后请求 GLFW 不可见窗口，供自动化客户端验证不弹 GUI | `compat/OffscreenWindowCompat.java` | 客户端离屏验证链路下线后移除 |
| `puzzle.autoconnect` | 未设置（关） | 置位后按 `host:port` 自动连接本地服务端（调试/联调钩子） | `fabric-api-shim/.../net/AutoConnect.java`、`compat/PanoramaCompat.java`、`boot/Bootstrap.java` | 网络双端联调完成、客户端自动连接不再需要后移除 |
| `puzzle.referenceScreenshot` | 未设置 | 参考图基准截图输出路径（Reference 探针） | `fabric-api-shim/.../net/ReferenceShot.java`、`boot/Bootstrap.java` | Reference 探针集退役时移除 |
| `puzzle.referenceTicks` | 未设置 | 参考图采样 tick 数（Reference 探针） | `fabric-api-shim/.../net/ReferenceShot.java`、`tools/reference_check.py` | 同上 |

## 2. Mixin 引擎与兼容旁路（P5 退役候选）

| 属性 | 默认值 | 作用 | 涉及类 | 退役条件 |
|---|---|---|---|---|
| `puzzle.mixins.apply` | `true` | Mixin 总开关；disabled 时不允许变换任何类 | `boot/Bootstrap.java`、`boot/ModLoaderImpl.java`、`kernel/mixin/UpstreamMixinEngine.java`、`mixin/MixinSettings.java` | 上游引擎成为唯一路径后，仅保留引擎选择、移除总开关旁路 |
| `puzzle.mixins.engine` | 缺省 = 上游（`upstream`） | 引擎选择器：`self`/`legacy`/`experimental`/`puzzle` 走自研回退，其余走上游 | `kernel/mixin/MixinEngines.java` | 自研回退适配器按审计清单迁出后移除 |
| `puzzle.mixins.skip` | `""` | 逗号分隔的跳过 Mixin 配置/类清单 | `mixin/MixinEngine.java` | 差分测试确认无需隔离后移除 |
| `puzzle.mixins.only` | `""` | 逗号分隔的仅启用清单（其余跳过） | `mixin/MixinEngine.java` | 同上 |
| `puzzle.mixins.strip` | `""` | 逗号分隔的剥离标记/选择器令牌 | `mixin/MixinEngine.java` | 静态选择器改写链路稳定后移除 |
| `puzzle.mixins.level` | `""` | Mixin 处理级别（`21` 等）门控 | `mixin/MixinEngine.java` | 级别门控不再需要后移除 |
| `puzzle.mixins.skipFabricApi` | false | 跳过 Fabric API 自带 Mixin 配置 | `mixin/MixinEngine.java` | Fabric API 装配路径稳定后移除 |
| `puzzle.mixins.bypass` | 未设置 | 绕过指定 Mixin 变换的调试旁路 | `kernel/transform/MixinTransformer.java` | 调试旁路随引擎切换移除 |
| `puzzle.mixins.rewriteExtras` | 未设置 | 是否重写 MixinExtras 选择器 | `kernel/mapping/MixinSelectorRewriter.java` | Extras 运行时兼容根治后复核 |
| `puzzle.mixininterface.off` | false | 关闭遗留 graft 接口注入旁路（`MixinInterfaceStage` / `MixinInterfaceInjection`） | `compat/MixinInterfaceInjection.java`、`kernel/transform/MixinInterfaceStage.java` | 上游 Mixin 接口合并成为唯一路径后移除 |
| `puzzle.mixininterface.nocopy` | false | graft 时不拷贝接口方法（仅字段/回放）的调试开关 | `compat/MixinInterfaceInjection.java` | 同上 |
| `puzzle.mutablefield.off` | false | 关闭 final 字段放宽阶段（`MutableFieldStage`） | `kernel/transform/MutableFieldStage.java` | final 放宽由上游/内核规则统一承接后移除 |
| `puzzle.plus` | `true` | 旧版兼容 plus-shim 总开关；false 时不再为 `class_*` 合成兼容 stub | `boot/GameClassLoader.java`、`plus/PuzzlePlus.java` | 兼容 stub 不再被任何真实模组需要后关闭并移除 |
| `puzzle.plus.mixins` | `""` | Fabric 模组 Mixin 配置白名单（逗号分隔） | `adapter/fabric/FabricAdapter.java` | plus 兼容层退役后移除 |
| `puzzle.plus.handlers` | false | 跨版本 Mixin handler 描述符修复开关 | `plus/CrossVersionMixinFix.java` | 同上 |
| `puzzle.fabricloader.nested` | `true` | 是否把 JiJ 内嵌 jar 作为可查询模组（嵌套发现） | `shim/FabricLoaderShim.java` | 嵌套发现由正式 loader 语义承接后复核 |
| `puzzle.fabricloader.lenient` | `true` | 宽松模式：允许引用未安装的兄弟/虚拟 mod id | `shim/FabricLoaderShim.java` | 严格依赖校验补齐后关闭 |
| `puzzle.commands.off` | false | 关闭 Fabric 命令注册回调装配 | `fabric-api-shim/.../command/v2/CommandRegistrationCallback.java` | 命令 API 正式落地后移除 |
| `puzzle.modloader.errors` | false | 模组加载失败标记；NeoForge 模组据此抑制自身渲染 | `neoforge-shim/.../fml/ModLoader.java` | 错误状态由正式 loader 暴露后移除 |
| `puzzle.packs` | 默认安装（双侧）；`false` 关闭 | 是否把模组 jar 装入资源包仓库（round8 起注册到客户端资源包仓库与专用服务端数据包仓库，不再仅限 `puzzle.side=client`） | `neoforge-shim/.../client/PuzzleModPacks.java` | 资源包装配链路稳定后复核 |
| `puzzle.packs.data.disabled` | false（即默认暴露 SERVER_DATA） | round8 新开关：置 `true` 时模组 jar 资源包不再暴露 `data/`（SERVER_DATA）条目；替代旧 `puzzle.packs.data`（已不再读取） | `neoforge-shim/.../client/JarPackResources.java` | 资源包装配链路稳定后复核 |
| `puzzle.autopuzzle` | 未设置（关） | 客户端自动演示/编排钩子；属性值为自动演示文件路径 | `neoforge-shim/.../client/autopuzzle/AutoPuzzle.java` | 自动演示功能下线后移除 |
| `puzzle.transform.cache` | false | 变换结果缓存（键含类名/侧/平台/管线快照/输入哈希） | `kernel/TransformPipeline.java` | 默认关闭以保证行为零变化；性能验证通过后可评估默认开启 |
| `puzzle.dump.transform` | 未设置 | 把每步 before/after 字节码落盘到指定目录（归因/差分） | `kernel/TransformPipeline.java` | 诊断用途；差分测试建立后按需保留 |

## 3. Forge-family（P4；registry 已默认启用，其余 opt-in）

| 属性 | 默认值 | 作用 | 涉及类 | 退役条件 |
|---|---|---|---|---|
| `puzzle.platform.family.access` | false | opt-in 把家族 ACCESS 阶段 `AccessChangeTransformer` 挂进类加载流水线（AW 之后、Mixin 之前） | `platform/forge/family/FamilyRuntime.java` | 家族 AT 成为平台默认装配后，移除 opt-in 属性 |
| `puzzle.platform.family.at.file` | `""` | 额外加载的 Forge 语法 AT 文件（平台路径分隔符分隔） | `platform/forge/family/FamilyRuntime.java` | 同上 |
| `puzzle.platform.family.profiles` | false | opt-in 把 Forge / NeoForge profile 注册进 `PlatformAdapters`；缺省不改变既有启动链路 | `platform/PlatformProfiles.java` | 平台 profile 默认注册后移除 |
| `puzzle.platform.family.registry` | **true（默认启用）** | 缺省/未识别值：Forge `DeferredRegister`/`RegistryObject`/`RegisterEvent` 委托家族 STAGED `RegistryService`（暂存→事件落地→freeze 快照）；显式 `-Dpuzzle.platform.family.registry=false` 为临时退回旧路径（NeoForge Pending 队列 + 直写原版注册表）的口子 | `forge-shim/.../registries/ForgeRegistryBridge.java`、`forge-shim/.../registries/DeferredRegister.java`、`forge-shim/.../registries/RegistryObject.java`、`forge-shim/.../registries/RegisterEvent.java`、`forge-shim/.../impl/ForgeRegisterEventDriver.java` | 家族注册表委托在真实模组矩阵 / Tier B 回归稳定后，移除 `=false` 退回口子与旧直写路径 |

## 4. 诊断/调试开关（`puzzle.debug.*`，开发期）

统一入口：`kernel/Diag.java`（`enabled(category)` 读 `puzzle.debug.<category>`）。所有调试开关缺省关闭，不改变启动默认行为；退役条件统一为：**对应探针/诊断需求关闭后，连同打印点一并移除**。

| 类别 | 代表属性 | 涉及类（示例） |
|---|---|---|
| 事件总线 | `puzzle.debug.events` | `forge-shim/.../eventbus/EventBus.java`、`neoforge-shim/.../bus/api/EventBus.java`、`platform/forge/family/lifecycle/EventBus.java`、`forge-shim/.../fml/event/lifecycle/ForgeLifecycleDriver.java`、`forge-shim/.../client/event/RegisterKeyMappingsEvent.java` |
| 注册表 | `puzzle.debug.registry` | `forge-shim/.../registries/RegisterEvent.java`、`neoforge-shim/.../registries/DeferredHolder.java` |
| Forge 生命周期/输入/屏幕 | `puzzle.debug.forge`、`puzzle.debug.forge.input`、`puzzle.debug.forge.screen`、`puzzle.debug.menu` | `forge-shim/.../fml/event/lifecycle/ForgeLifecycleDriver.java`、`forge-shim/.../impl/ForgeInputEvents.java`、`forge-shim/.../impl/ForgeScreenEvents.java`、`neoforge-shim/.../fml/event/lifecycle/LifecycleEventDriver.java`、`forge-shim/.../ModLoadingContext.java` |
| Mixin 诊断 | `puzzle.debug.mixin`、`puzzle.debug.mixin.configs`、`puzzle.debug.mixin.stack`、`puzzle.debug.mixin.verify`、`puzzle.debug.mixindump`、`puzzle.debug.mixindumpcfg`、`puzzle.debug.mixinnames`、`puzzle.debug.mixintime` | `boot/GameClassLoader.java`、`compat/MixinInterfaceInjection.java`、`kernel/transform/AbstractDefaultMethodCompat.java`、`kernel/transform/MixinTransformer.java`、`boot/Bootstrap.java`、`mixin/MixinEngine.java` |
| 字节码 dump | `puzzle.debug.dump`、`puzzle.debug.dumpcompat`、`puzzle.debug.dumpdr`、`puzzle.debug.classsource`、`puzzle.debug.classsource.match`、`puzzle.debug.graft` | `kernel/transform/MixinTransformer.java`、`boot/GameClassLoader.java`、`compat/MixinInterfaceInjection.java` |
| 方块/方块实体 | `puzzle.debug.be`、`puzzle.debug.blockholder`、`puzzle.debug.layers` | `compat/BlockEntityTypeNullCompat.java`、`compat/BlockHolderBridge.java`、`compat/EntityModelSetCompat.java`、`compat/LayerDefinitionsCompat.java` |
| 命令/缓冲/网络 | `puzzle.debug.commands`、`puzzle.debug.packet`、`puzzle.debug.payload` | `compat/ArgumentTypeDebug.java`、`compat/BufferDebug.java`、`compat/PacketDecodeDebugCompat.java`、`fabric-api-shim/.../networking/PayloadChannel.java` |
| 客户端屏幕/表单/创造栏 | `puzzle.debug.screen`、`puzzle.debug.hooks`、`puzzle.debug.connect`、`puzzle.debug.audit`、`puzzle.debug.autoworld`、`puzzle.debug.form`、`puzzle.debug.formcmd`、`puzzle.debug.formmode`、`puzzle.debug.formprobe`、`puzzle.debug.creative`、`puzzle.debug.creative.count`、`puzzle.debug.creative.pick`、`puzzle.debug.creative.roundtrip`、`puzzle.debug.creative.tab`、`puzzle.debug.devkit` | `neoforge-shim/.../client/gui/PuzzleScreenHooks.java`、`neoforge-shim/.../client/gui/DevKitDriver.java`、`neoforge-shim/.../client/CreativeTabRefresher.java` |
| 实体/渲染 | `puzzle.debug.entities`、`puzzle.debug.entities.dump`、`puzzle.debug.entityprobe`、`puzzle.debug.geckodiag` | `neoforge-shim/.../client/gui/PuzzleScreenHooks.java`、`compat/EntityFluidHeightCompat.java`、`neoforge-shim/.../client/event/EntityRenderersDriver.java`、`neoforge-shim/.../event/entity/EntityAttributeCreationEvent.java` |
| 数据包/配方 | `puzzle.debug.datapack`、`puzzle.debug.createRecipe`、`puzzle.debug.createRecipeJar`、`puzzle.debug.createRecipeEntry` | `neoforge-shim/.../registries/DataPackRegistryDriver.java`、`neoforge-shim/.../client/PuzzleCreateRecipeProbe.java` |
| 世界加载/其他探针 | `puzzle.debug.worldload`、`puzzle.debug.yumi`、`puzzle.debug.fabricloader`、`puzzle.debug.fabricloader.stack`、`puzzle.debug.adapter`、`puzzle.debug.modlist` | `compat/WorldLoadDebugCompat.java`、`shim/FabricLoaderShim.java`、`adapter/AdapterRegistry.java`、`boot/Bootstrap.java` |

> 完整键值可由如下命令复核（排除类名常量误报）：
> `grep -RhoE 'System\.getProperty\("[^"]+"|Boolean\.getBoolean\("[^"]+"' src forge-shim neoforge-shim fabric-api-shim plus-shim`

## 5. 变更规则

- 新增开关必须在本表登记：属性名、默认值、作用、涉及类、退役条件；不允许在生产代码里留未登记的 `puzzle.*` 属性。
- 兼容旁路开关默认值不得随意翻改；关闭某个旁路属于行为变更，必须过 G2 内核自测 + 对应 Tier A/Tier B 回归（见 ADR-0005 §4.4）。
- 诊断开关只用于本地探针/归因；不得作为生产兼容性的依赖路径。
