# Round8 / WS-EV：Forge 进服场景与事件语义缺口补齐

> 工作流：WS-EV（事件桩 / 桥接 / 语义）。
> 独立 worktree：`E:\Minecraft-Puzzle-wt\r8-forge-events`，分支 `p4/r8-forge-events`，基线 commit `1922352`。
> 依据：`docs/FORGE_COMPAT.md` §7.1 / §7.2 / §7.3 / §1.3、`docs/HANDOVER.md` §0。
> 范围排除：§7.4 能力 / 网络 / 流体；Tier B 模组采样；`PlayerXpEvent`（归并行 Tier B 流，本批未新增）。

## 0. 环境与基线

- Windows + Git Bash；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；`PUZZLE_META` / `PUZZLE_VERSION_JSON` 指向本机 1.21.1-NeoForge 21.1.268；先 `unset _JAVA_OPTIONS`。
- 游戏 jar（`run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`）用于 `javap` 核对 1.21.1 Mojmap 字段 / 方法名，不凭记忆 shadow。
- 对照真实事件总线字节码：`eventbus-6.2.33.jar`，`EventBusEngine` 不持有任何 `Result` 引用（结果存在事件对象上，不跨监听器合并）。

## 1. 进服 / 交互场景（§7.1）

### 1.1 `PlayerTickEvent`（逐玩家 Pre / Post）

- **状态**：触发点既有，本批复核无回归；离线 / 无头矩阵无玩家，未实测派发。
- 触发链：`TickEventsCompat` 打 `Player.tick()` HEAD / RETURN → `ForgeEvents.prePlayerTick` / `postPlayerTick`（`TickEvent.PlayerTickEvent.Pre` / `.Post`）。
- `javap` 核实：`net.minecraft.world.entity.Player` 声明 `public void tick()V`。
- 探针：`forge-demo` 订阅 `PlayerTickEvent.Pre`，首条命中打印 `[ForgeDemo] player tick pre fired (player=...)`。
- **边界**：离屏客户端不进世界、专用服务端无连接玩家，两条烟测日志均未出现该探针行；真实进服逐 tick 派发仍需联机环境补测（见 §4）。

### 1.2 `PlayerInteractEvent`

- **`RightClickEmpty`**：现有实现链完整，本批核对后无需补齐——
  - 补丁 `ForgePlayRightClickEmptyCompat` 打 `Minecraft#startUseItem()` HEAD；
  - 桥接 `ForgeClientEvents.rightClickEmpty(Minecraft)`：仅在持手为空且命中目标为 `null` / `MISS` 时按手投递不可取消的 `RightClickEmpty`；
  - `CompatPatches` 已注册该补丁。
- **`EntityInteract` / `EntityInteractSpecific` / `LeftClickBlock`**：既有补丁（`ForgePlayInteractCompat`、`ForgePlayLeftClickCompat`）未改动，回归验收通过（§3），确认无回退。
- **`cancellationResult` 三态映射**：按既有决策不接（交互取消固定映射 `InteractionResult.FAIL`），文档说明，不做反向工程。
- **边界**：真实持手与方块 / 实体交互场景在离屏矩阵测不到；`RightClickEmpty` 探针未在离线日志命中。

### 1.3 `BlockEvent.EntityPlaceEvent` / `EntityMultiPlaceEvent`（新增触发点）

- **状态**：类与 `BlockSnapshot` 形状既有；本批在方块放置入口新增桥接 + 补丁 + 注册；缺运行期放置实证（§4）。
- 桥接（`forge-shim/.../impl/ForgeEvents.java`）：
  - `onBlockPlace(UseOnContext)`：由 `context.getLevel()` / `getClickedPos()` 构造 `BlockSnapshot`，取朝向方块状态，投递 `EntityPlaceEvent`，返回 `event.isCanceled()`；异常兜底 `report(...)` 后返回 `false`，不打断放置主流程。
  - `onMultiPlace(BlockPlaceContext)`：投递 `EntityMultiPlaceEvent`，返回取消态；异常兜底同上。
- 补丁（新增 `src/main/java/dev/puzzle/compat/ForgePlayBlockPlaceCompat.java`）：
  - 目标 `net.minecraft.world.item.BlockItem`；`useOn(UseOnContext)` 与 `place(BlockPlaceContext)` HEAD 注入布尔取消钩子，取消 → 返回 `InteractionResult.FAIL`；未取消时原方法体原样执行。
  - 字节码沿用既有 `ForgePlayInteractCompat` 信封：`ClassWriter(0)`（不 `COMPUTE_FRAMES`）、显式 `F_SAME` 帧、不分配新局部；`maxStack` 取 2。
- 注册：`CompatPatches` 追加一行 `stages.add(new PatchTransformer("ForgePlayBlockPlaceCompat", ...))`。
- **运行证据**：两条烟测日志均出现 `[Puzzle] compat: forge block place/multi-place events wired into net.minecraft.world.item.BlockItem`，补丁在加载期干净落表，无 transform 错误。
- **形状限制**：`EntityMultiPlaceEvent` 的快照表为单条占位（由点击位置构造）；真实双半方块快照采集与回滚未建模。取消仍以 `FAIL` 否决放置。
- **边界**：服务端烟测无玩家放置方块，离线矩阵未触发 place / multi-place 事件；运行期放置实证待联机环境补测。

### 1.4 `BuildCreativeModeTabContentsEvent` 进服刷新路径

- **状态**：路径核对完成；进服后刷新被 `client.level != null` 门控，离线无世界，未实测刷新分支。
- 触发链（`CreativeTabGuard.refreshIfNeeded` → `CreativeTabRefresher.clearCachedContents`）：
  - `clearCachedContents` 先判 `Minecraft.getInstance() == null || minecraft.level == null`，为 `null` 直接返回；
  - 非空时清空各 `CreativeModeTab.displayItems`，`tab.buildContents(parameters)` 重建；
  - 重建过程中 `fireContents` → `ForgeCreativeTabDriver.fire(tab, parameters, contents)` 投递 Forge 标签页内容事件，监听器 `accept(ItemStack/...)` 后按插入序回写。
- **边界**：离屏标题屏 `level` 为 `null`，刷新分支不执行；进服后（`level` 就绪）的二次重建与事件再次派发，离线矩阵无法覆盖。

### 1.5 `ClientPacketListenerMixin` 的 `@Shadow` 定位修复

- **问题**：进世界路径报 `field not located`。
- **`javap` 核对结论**：1.21.1 Mojmap 中 `minecraft` / `connection` 字段声明在父类 `ClientCommonPacketListenerImpl`（`protected final Minecraft minecraft; protected final Connection connection;`），不在子类 `ClientPacketListener` 上；子类 mixin 上的 `@Shadow` 继承字段定位失败。`getConnection()` 方法本身声明在 `ClientPacketListener` 上。
- **修复**：
  - 移除两个字段 `@Shadow`（连同 `@Final`）；
  - 事件回调内改用 `Minecraft.getInstance()`；
  - 保留 `@Shadow public abstract Connection getConnection();`（方法声明在目标类上，可直接 shadow）。
- 编译 / 加载期无 `NoSuchField` / `NoSuchMethod` / 校验错误。

## 2. 形状桩 / 语义（§7.2 / §7.3）

### 2.1 `RegisterClientCommandsEvent`

- **状态**：保持形状桩，未接触发桥。
- 依据：vanilla 客户端命令调度器在 `ClientPacketListener` 内部构建，Puzzle 没有干净的注入点；真实 Forge 的客户端命令注册阶段在 vanilla 无对应位置。类形态与访问器（`getDispatcher()` / `getBuildContext()`）对齐 1.21.1，供模组引用 / 订阅类加载；监听器当前不会运行。
- 诚实说明：本批未找到可行挂点，不伪造派发。

### 2.2 `RenderTooltipEvent.GatherComponents` 右侧回写

- **状态**：`Either.right` 侧 `TooltipComponent` 保留并可被探针读回；**残留缺口**：未真正追加进渲染用 tooltip 列表。
- 实现：`ForgeClientEvents.gatherComponents` 收集 `Either.right` 条目到 `RIGHT_RETAINED` ThreadLocal，暴露 `retainedRightComponents()`；`Either.left` 的 `Component` 按序回写。
- 探针证据（离屏客户端）：`[ForgeDemo] tooltip gather fired (no crash)`、`[ForgeDemo] tooltip probe lines=1 right-side retained=1`。
- **残留缺口**：vanilla tooltip 的 `Component` 列表无法表达自定义 `TooltipComponent`；要把匹配的 `ClientTooltipComponent` 真正追加到渲染列表，需要 `GuiGraphics` 渲染管线钩子。本批未实现，维持现状。

### 2.3 `ScreenEvent.Opening` 替换回写

- **状态**：替换屏经 `@ModifyVariable` 写回；离屏证据为 Opening 事件派发与 init post。
- 机制：HEAD 注入无法改写传入形参，因此桥接 `screenOpening` 把监听器 `setNewScreen` 的替换屏暂存到 `OPENING_REPLACEMENT` ThreadLocal；配套 `@ModifyVariable(method="setScreen", at=@At("HEAD"), index=1)` 的 `openingReplacement(original)` 读取后清除，替换屏覆盖原参数。事件取消时 `OPENING_REPLACEMENT` 置 `null`，HEAD 已取消 vanilla 主体。
- 空参守卫：`newScreen == null`（关屏）直接走 vanilla 主体，不经桥接、不取消；避免把关屏误判为 Opening 取消。
- 探针证据（离屏客户端）：`[ForgeDemo] screen opening (TitleScreen -> TitleScreen)`、`[ForgeDemo] screen init post (TitleScreen)`。
- **边界**：离线未触发真实屏替换（标题屏 → 标题屏）；替换生效的完整路径待界面交互场景验证。

### 2.4 `Event.getResult` / `@HasResult` 合并裁决语义

- **对齐真实 Forge eventbus 6.2.x**：总线**不跨监听器合并** DENY / ALLOW；结果存事件对象上，消费方 `getResult()` 读到的是最后一个监听器写入的值（末写覆盖先写）。
- 自测（`PlatformForgeFamilySelfTest.verifyForgeBusResultSemantics()`）覆盖：
  - HIGH 监听器写 `DENY`、NORMAL 监听器写 `ALLOW`，执行顺序 HIGH→NORMAL，最终结果 `ALLOW`（末写生效，无合并）；
  - 消费方经 `isAllowed()` 读到存储结果；
  - 取消事件：`receiveCanceled=false` 的监听器被跳过，`receiveCanceled=true` 的仍收到；
  - 非 cancelable 事件调 `setCanceled` 抛 `UnsupportedOperationException`；
  - 非结果事件拒绝 `getResult`。
- 自测日志（gate 内 `platform-forge-family` 组）：`result is last-written (no cross-listener merge)`、`consumer reads stored result via isAllowed`、`canceled non-receiving listener skipped`、`non-cancelable event rejects setCanceled`。

### 2.5 `FMLClientSetupEvent.enqueueWork`

- **状态**：队列 / 内联 / 异常语义核对并补齐，自测覆盖内联与异常路径。
- 实现（`ParallelDispatchEvent.enqueueWork`）：
  - 当前线程为渲染线程，或 `Minecraft.getInstance()` 为 `null`（专用服务端）：供应商**内联执行**，future 直接完成 / 异常完成；
  - 非渲染线程：提交 `minecraft.execute(...)` 客户端任务队列，future 在任务执行后完成；
  - 供应商抛异常：`future.completeExceptionally(...)`，不把异常抛出 `enqueueWork`。
- 客户端任务队列排空：`MinecraftTaskDrainCompat` 在 `Minecraft.doWorldLoad` 等待循环头部调 `runAllTasks()` 排空（vanilla 等待循环走 `runTick(false)`，会跳过 `runAllTasks()`）。
- 自测：`enqueueWork inline completes with value`（`42` 已完成、非异常）、`enqueueWork exceptional completes exceptionally`。
- **边界**：离线自测无真实 `Minecraft` 实例，队列入队路径未被运行期覆盖；首 tick 排空 / 非渲染线程阻塞语义待联机环境验证。

### 2.6 `CustomizeGuiOverlayEvent.Chat`

- **状态**：偏移桥接既有；标题屏阶段 Chat 覆盖层不渲染，偏移生效未实测。
- 实现：`onChatRenderStart(ChatComponent, GuiGraphics, partialTick)` 投递事件，按 `posX/posY` 差值（Y 除以 chat scale）`pushPose` + `translate`；`onChatRenderEnd` 配对 `popPose`。无监听器时零姿态改动。
- **边界**：离线 HUD 未产生消息，平移是否按预期偏移，待真实 HUD 场景验证。

## 3. 实测命令与关键输出

环境：见 §0。命令均在独立 worktree 执行；主检出 `E:\Minecraft-Puzzle` 未读写 / 构建 / 提交。

| 验收项 | 命令 | 结果 |
|---|---|---|
| 统一构建 | `./build.sh` | **EXIT=0**；`forgedemo.jar` 等探针包构建完成；`build.log` 无 `ERROR` / `error:` / 新增告警 |
| 内核门禁 | `./tools/kernel_gate.sh` | **EXIT=0**；`kernel-pipeline` 36/0、`patch-rules` 35/0、`kernel-mapping` 44/0、`platform-forge-family` 169/0、`registry` 111/0、`attachment` 62/0、`network` 20/0 → 合计 **477 checks / 0 failed**（round7 基线 468，未退化）；边界 `violations=0` |
| conformance 构建 | `python tools/conformance.py build` | **EXIT=0** `compiled=8 skipped=0` |
| conformance 运行 | `python tools/conformance.py run --timeout 120 --port 27104` | **EXIT=0** `run: pass (ok)`；`run.log` 0 `ERROR` / 0 `Exception` |
| conformance 校验 | `python tools/conformance.py verify` | **EXIT=0** `pass=8 skip=0 fail=0 total=8`（8/8 PASS） |
| 服务端烟测 | `./puzzle --target server --game-dir run-test --mods run-test/mods --accept-eula --version-json <json> -- --nogui`（`timeout 45`） | 退出 124（timeout 预期）；`Done (5.551s)!`；**ERROR 0** |
| 离屏客户端烟测 | `./puzzle --target client --game-dir run-test/client-offscreen --mods run-test/mods --version-json <json>`，`PUZZLE_JAVA_OPTS="-Dpuzzle.offscreen=true"`（`timeout 40`） | 退出 124（timeout 预期）；标题屏可达；`offscreen window hook installed`；探针行见 §2.2 / §2.3 |

### 3.1 服务端烟测残留（既有 / 非本批回归）

- 唯一异常链：`CoordinatesDisplay`（client-only 模组）在专用服务端构造期 `InvocationTargetException` → `NullPointerException`（`BoxLib ClientUtils.getClient()` 为 `null`）。属既有问题，Tier B 车道；Puzzle 记录并继续，不致命。
- 服务端日志未触发 place / multi-place / player-tick / login 探针（无连接玩家、无放置）。

### 3.2 离屏客户端烟测残留（既有 / 非本批回归）

- 2 条 `ERROR`：① 隔离资产目录缺资源索引 `indexes/17.json`；② `Couldn't set icon`（`FileNotFoundException: icons/icon_16x16.png`）。均为既有环境 / 资源缺失。
- 若干 Tier B 模组 mixin（Controlling / NoChatReports）在加载期 `loading untransformed`，`org.spongepowered` 异常仅出现在 INFO 诊断行；3 条 demo 探针物品模型 `FileNotFoundException`（demo 未随包发 model json，WARN）。
- 无本批改动引入的 `VerifyError` / `NegativeArraySizeException` / `NoClassDef` / `NoSuchMethod` / `NoSuchField`。

## 4. 诚实限制（未实测 / 仅形状）

- **联机 / 进世界环境未做**：`PlayerTickEvent` 逐 tick 派发、`EntityPlaceEvent` / `EntityMultiPlaceEvent` 放置实证、进服后 `BuildCreativeModeTabContentsEvent` 二次刷新、`Chat` 覆盖层偏移、Opening 真实屏替换、`enqueueWork` 非渲染线程队列排空——离线 / 无头矩阵均无法覆盖，需有玩家进服的环境补测。
- **`RegisterClientCommandsEvent`**：仅类形状，无触发桥；vanilla 无对应客户端命令注册阶段。
- **Tooltip 右侧自定义组件**：保留到 `RIGHT_RETAINED` 可读回，但未追加进渲染用列表；渲染管线钩子未实现。
- **`EntityMultiPlaceEvent` 快照表**：单条占位，未建模双半方块快照采集 / 回滚。
- **`cancellationResult` 三态**：按既有决策不接，取消固定映射 `FAIL`。
- 本批未新增 `PlayerXpEvent`（并行 Tier B 流负责）；未触碰 §7.4 能力 / 网络 / 流体与 Tier B 模组采样。

## 5. 共享文件交集与合并注意点

| 文件 | 本批改动 | 交集说明 |
|---|---|---|
| `src/main/java/dev/puzzle/compat/CompatPatches.java` | 仅新增一行 `stages.add(new PatchTransformer("ForgePlayBlockPlaceCompat", ...))` | 共享补丁注册表；合并时注意与其它工作流对该文件的增量行并存，勿覆盖既有 `ForgePlayInteractCompat` / `ForgePlayRightClickEmptyCompat` 等注册 |
| `forge-shim/.../impl/ForgeEvents.java` | 新增 `onBlockPlace` / `onMultiPlace` 桥接（含 `BlockSnapshot` 构造、异常兜底） | 本工作流独有增量；未改既有桥接方法签名 |
| `forge-shim/.../impl/ForgeClientEvents.java` | `OPENING_REPLACEMENT` / `openingReplacement()`；`RIGHT_RETAINED` / `retainedRightComponents()`；gatherComponents 收集右侧 | 本工作流独有增量 |
| `fabric-api-shim/.../mixin/ClientPacketListenerMixin.java` | 移除继承字段 shadow，改 `Minecraft.getInstance()` + `@Shadow getConnection()` | 本工作流独有改动 |
| `fabric-api-shim/.../mixin/ForgeScreenOpenMixin.java` | HEAD 事件投递 + `@ModifyVariable(index=1)` 替换回写；空参关屏守卫 | 本工作流独有改动 |
| `tools/kernel_selftest/PlatformForgeFamilySelfTest.java` | `verifyForgeBusResultSemantics()` + 3 个 fixture 事件类；main 内调用 | 本工作流独有增量 |
| `forge-demo/src/forgedemo/ForgeDemoClientEvents.java` | Opening / PlayerTick.Pre / EntityPlace / EntityMultiPlace 订阅；tooltip 探针读回右侧保留数 | 探针增量，不改其它 probe 契约 |
| `src/main/java/dev/puzzle/compat/ForgePlayBlockPlaceCompat.java` | 新增补丁类（AGPL 标准头） | 新增文件 |

- `puzzle.mixins.json`：无新 mixin 注册（`ClientPacketListenerMixin`、`ForgeScreenOpenMixin` 既有登记在列）。
- `ForgeLifecycleDriver.java`：本批无需增量。
- 未改动：`docs/HANDOVER.md`、`docs/FORGE_COMPAT.md`、`docs/COMPAT_SWITCHES.md`、`docs/round6/*`、`docs/round7/*`、`conformance/matrix-report.json`；`conformance/report.json` 为运行生成产物，提交前已还原基线。
- 日志仅放 worktree 内被 gitignore 的 `run-test/logs/`，不入库。

## 6. 未做 / 后续

- 联机 / 进世界环境补测 §7.1 全部事件（PlayerTick、放置交互、进服标签页刷新、HUD Chat 偏移、Opening 替换、队列排空）。
- 渲染管线 tooltip 钩子：把自定义 `ClientTooltipComponent` 追加进渲染列表。
- 客户端命令注册可行挂点调研（`RegisterClientCommandsEvent` 触发桥）。
- `EntityMultiPlaceEvent` 双半方块快照采集 / 回滚建模。
