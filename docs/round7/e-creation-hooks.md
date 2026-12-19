# round7 阶段 E：对象创建钩子（capability 自动挂载）

- 分支：`p4/e-creation-hooks`（基线 `b632183`，含 round6 整合 + 新 AGPL 标准头）
- 日期：2026-12-19
- 范围：为 Entity / BlockEntity / ItemStack / Level 接上真实对象创建钩子，构造时自动投递 `AttachCapabilitiesEvent`，把 provider 挂入 family `AttachmentService`，并提供对象级 token 解析。
- 依据：[ADR-0007](../adr/0007-forge-family-attachment.md) §6；[round6 阶段 E](../round6/e-capability.md)；[ADR-0003](../adr/0003-platform-forge-family.md) 阶段 E。
- 约束：只做对象创建钩子及其必需最小部分；不扩到完整序列化/网络同步；不改 `tools/kernel_gate.sh`、既有 family 自测与 registry/network 自测。

## 1. 设计概览

### 1.1 分层落点

| 层 | 文件 | 职责 |
|---|---|---|
| shim 桥接 | `forge-shim/src/net/minecraftforge/impl/CapabilityAttachBridge.java` | 四个静态创建入口；廉价早停；异常隔离；构造并投递 `AttachCapabilitiesEvent`；对象级 `resolve(owner, capability, side)` 读 `AttachmentService` 解析 provider |
| compat 字节码补丁 | `src/main/java/dev/puzzle/compat/AttachCreationHookCompat.java` | 按目标根类映射桥接方法；在符合条件的构造器尾部注入 `INVOKESTATIC`；幂等；`FrameSafeWriter` 补帧 |
| 管线注册 | `src/main/java/dev/puzzle/compat/CompatPatches.java` | 以 `PatchTransformer("AttachCreationHookCompat", ...)` 注册到 compat 阶段 |
| 自测扩充 | `tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java` | 新增桥接入口/对象级 resolver 检查（自动挂载与显式挂载同一存储与解析路径） |
| 探针证据 | `conformance/tier-a/probe-capability/**` | game-bus 监听 `AttachCapabilitiesEvent`；对真实创建对象挂载 provider 并经桥接 resolver 查询，按对象类型各打一条证据行 |

### 1.2 数据流

1. **构造尾部触发**：原版类加载经 compat 管线，补丁在目标构造器最后一条 `RETURN` 前调用桥接入口（`ALOAD 0` + `INVOKESTATIC`）。
2. **桥接投递事件**：桥接先查游戏总线是否有 `AttachCapabilitiesEvent` 监听者；无监听者直接返回。有则以 `obj.getClass()` 为泛型类型构造事件，投递到共享游戏总线。
3. **监听者挂载**：mod 监听者在事件上 `addCapability(ResourceLocation, ICapabilityProvider)`；事件把 provider 镜像到 `AttachmentService`（owner = 新构造对象，key = 能力命名标识）。
4. **对象级解析**：`CapabilityAttachBridge.resolve(owner, capability, side)` 遍历该 owner 的附件条目，`instanceof ICapabilityProvider` 后经 `CapabilityManager.resolve` 解析，首个 present 的 `LazyOptional` 胜出；解析自动挂载与显式挂载的 provider 走同一路径。

## 2. 分类型接入情况

| 对象类型 | 是否接钩子 | 注入点（构造器描述，1.21.1 mojmap） | 调用时机 | 实测证据（conformance 运行日志） |
|---|---|---|---|---|
| `net.minecraft.world.entity.Entity` | ✅ 已接 | 唯一构造器 `(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V` 尾部 | 实体构造完成后；`onEntity(Object)` | `real-attach type=MinecartChest resolve present=true instance=ProbeImpl[probe]` |
| `net.minecraft.world.level.block.entity.BlockEntity` | ✅ 已接 | 唯一构造器 `(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V` 尾部 | 方块实体构造完成后；`onBlockEntity(Object)` | `real-attach type=ChestBlockEntity …`、`real-attach type=SpawnerBlockEntity …` |
| `net.minecraft.world.item.ItemStack` | ✅ 已接（仅基类收口） | 最深委托基类构造器 `(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/core/component/PatchedDataComponentMap;)V` 尾部；跳过 `(Ljava/lang/Void;)V` 空栈单例 | 物品栈构造完成后；`onItemStack(Object)`；公开委托构造器经基类收口，真实栈只触发一次 | `real-attach type=ItemStack resolve present=true instance=ProbeImpl[probe]` |
| `net.minecraft.world.level.Level` | ✅ 已接 | 唯一受保护构造器 `(Lnet/minecraft/world/level/storage/WritableLevelData;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/core/Holder;Ljava/util/function/Supplier;ZZJI)V` 尾部；`ServerLevel` / `ClientLevel` 经继承复用 | 关卡构造完成后；`onLevel(Object)` | `real-attach type=ServerLevel resolve present=true instance=ProbeImpl[probe]` |

> 探针按对象类型去重打印，避免高频 `ItemStack` 构造路径刷屏；同一类型后续创建的对象同样会挂载与解析，只是不重复打日志。

## 3. 性能 / 递归 / 引导期防护

- **廉价早停**：无 `AttachCapabilitiesEvent` 监听者时桥接在构造事件前返回；门禁 classpath 不含 MC 依赖库，桥接层不持有 `net.minecraft.*` 类型引用，事件类型由 `obj.getClass()` 取得，避免传递类加载。
- **异常隔离**：事件投递与监听者抛出的任何 `Throwable` 都被桥接捕获并打印，不回传原版构造路径。
- **避免递归**：桥接只保存对象引用并派发事件，不构造新的原版对象；注入点在构造尾部，不在构造器内部字段赋值路径上。
- **幂等**：补丁检测目标方法内是否已存在指向桥接类的 `INVOKESTATIC`，重复转换不会二次插入。
- **引导期容忍**：监听者在 mod 构造阶段注册；世界/实体/物品栈在其后创建，早于监听者注册的构造因早停开销可忽略。

## 4. 诚实限制（未在本轮实现）

1. **失效生命周期未接**：对象摘除/卸载时的 `LazyOptional.invalidate()`、能力 dispatcher 摘除与附件回调真实时序未接；当前回调仅在条目替换或显式移除时触发。
2. **序列化 / 网络同步未实现**：未对齐 Forge `CapabilityStorage`；附件只在运行期存在于 `AttachmentService`，存档与多人一致性未验证。
3. **vanilla 根类能力方法未移植**：尚未向 Entity/BlockEntity/ItemStack/Level  graft Forge 风格 `getCapability(Capability, Direction)`；当前对象级解析经 `CapabilityAttachBridge.resolve` 完成。
4. **泛型事件过滤未对齐**：本总线不按 `GenericEvent#getGenericType()` 过滤，监听 `AttachCapabilitiesEvent<Entity>` 的回调同样会收到 BlockEntity/ItemStack/Level 事件；与真实 Forge 泛型分派的差异待 Tier B 回归校准。
5. **NeoForge attachment 桥未动**：`AttachmentType` / attachment-data 到同一 `AttachmentService` 的对齐属后续阶段（阶段 H）。

## 5. 集成注意

- **未改动**：`tools/kernel_gate.sh`、`PlatformForgeFamilySelfTest.java`、`PlatformForgeFamilyRegistrySelfTest.java`、`PlatformForgeFamilyNetworkSelfTest.java`；family `AttachmentService` 既有契约保持兼容，自测只增检查不删覆盖。
- **新增自测未挂门禁**：`PlatformForgeFamilyAttachmentSelfTest` 已在 round6 接入门禁；本轮在其内扩充检查，未新增独立 selftest，因此**无需主代理再接门禁**。
- **并行分支避让**：WS-1 并行修改 `forge-shim/.../registries/*`、`ForgeRegisterEventDriver`、`COMPAT_SWITCHES.md`、`ADR-0006`；本轮只触碰 `capabilities/*`、`AttachCapabilitiesEvent`、`impl/CapabilityAttachBridge`、compat 钩子与探针，未改上述并行文件。
- **产物不入库**：`build/`、`conformance/build/`、`run-test/`、`*.log` 已被 `.gitignore` 排除；桥接类随 `build/puzzle.jar` 在运行期由游戏类加载器可见。
- **合并提示**：若并行分支在 `net.minecraftforge.common.capabilities` 下新增同名类型，以本分支契约为准；`ICapabilityProvider` 的默认空实现与既有二进制/源码兼容。

## 6. 验证命令与关键输出

环境变量（Git Bash）：

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
export PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"
```

| 命令 | 退出码 | 关键输出 |
|---|---|---|
| `./build.sh` | 0 | `built build/puzzle.jar`；仅既有 `Unsafe` 预览 API 告警 |
| `./tools/kernel_gate.sh` | 0 | 边界 I1/I2 PASS；`[platform-forge-family-attachment] 62 passed, 0 failed`；family 160 / registry 106 / network 20 / patch-rules 35 全 0 failed |
| `python tools/conformance.py build` | 0 | `build: compiled=8 skipped=0` |
| `python tools/conformance.py run --timeout 75 --port 26902` | 0 | `run: pass (ok)` |
| `python tools/conformance.py verify` | 0 | `pass=8 skip=0 fail=0 total=8`；`probe-capability` PASS |
| `python tools/conformance.py report` | 0 | `Tier A compiled=8 skipped=0` |
| 默认服务端烟测 `timeout 45 ./puzzle --target server --game-dir run-test --mods run-test/mods-rebase --version-json "$PUZZLE_VERSION_JSON" --libraries-dir "$PUZZLE_META/libraries" -- --nogui --port 26903` | 124（超时预期） | `ERROR` 计数 0；`Done (1.415s)!`；四个目标根类各安装 1 个构造器钩子 |

### 6.1 探针证据行（真实对象创建路径）

```
[probe-capability] constructed
[probe-capability] capability registered: probe-capability:probe token=CapabilityToken[dev.puzzle.conformance.capability.ProbeCapability$ProbeImpl]
[probe-capability] attached keys=[probe-capability:probe]
[probe-capability] attachment snapshot keys=[probe-capability:probe]
[probe-capability] resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ItemStack resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ServerLevel resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=MinecartChest resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ChestBlockEntity resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=SpawnerBlockEntity resolve present=true instance=ProbeImpl[probe]
```
