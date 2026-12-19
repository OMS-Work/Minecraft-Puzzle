# ADR-0006：platform-forge-family 注册表委托（STAGED → 批量落地 → 冻结）

- 状态：已接受（2026-12-19，P4 阶段 D）；委托路径 opt-in（`-Dpuzzle.platform.family.registry=true`），默认启动链路不变
- 适用范围：`src/main/java/dev/puzzle/platform/forge/family/registry/**`；`forge-shim/src/net/minecraftforge/registries/{ForgeRegistryBridge,DeferredRegister,RegistryObject,RegisterEvent}.java`；`forge-shim/src/net/minecraftforge/impl/ForgeRegisterEventDriver.java`；`conformance/tier-a/probe-registry`
- 依据：《Forge 块路线纠正与重构方案》§3.3 / §4.1 阶段 D；[ADR-0003](0003-platform-forge-family.md)（阶段 D 契约骨架与迁移清单）
- 关联：[ADR-0001](0001-kernel-invariants.md)（I1 内核零平台/原版类型、I2 变换只在管线内）

## 1. 背景

ADR-0003 只交付了 `RegistryService` 的暂存/冻结骨架：`register` 覆盖写、没有注册窗口状态、
`freeze` 不会落地任何条目，也没有回调/视图 API；forge 侧 `DeferredRegister` 实际把条目委托给
NeoForge 的 `DeferredHolder`/`flushAll()` 队列（并镜像一份到 `Pending` 供 RegisterEvent 直接写原版注册表），
`RegistryObject.get()` 直接调用 supplier，`RegisterEvent` 直接 `Registry.register` 写原版注册表，
三者都没有真正经过 family `RegistryService`。阶段 D 要求：`DeferredRegister`/`RegistryObject`/`RegisterEvent`
真正委托 `RegistryService`（STAGED：暂存 → 事件批量落地 → freeze 生成不可变快照；窗口外/冻结后写入抛
`IllegalStateException` 而非静默忽略；重复 key first-wins；`RegistryObject` 经 service 解析值/存在性），
同时不破坏默认启动链路、6 模组 + BoxLib 服务端烟测、`kernel_gate` 与 conformance `probe-registry`。

## 2. 决策

1. **增强 family `RegistryService<T>`（保持零平台/原版编译期 import、旧签名兼容）**：
   - 窗口状态机 open → closed → frozen；`register`（已构造值）/`stage`（延迟工厂）在窗口外或冻结后一律抛
     `IllegalStateException`；重复 `(registryKey, id)` first-wins（`stage` 返回 `false`）。
   - 新增 `LandingHandler<T>` 回调 `(registryKey, id, value) -> acceptedValue`，平台写入动作留在 shim 侧；
     `land(registryKey)` 按注册表批量落地、`landAll()` 全量落地、冻结后 `land/landAll` 抛 `IllegalStateException`。
   - `freeze()`：关窗 → 尽力落地未落地条目 → 仅把已落地且有解析值的条目放入不可变快照；幂等；可选
     `FreezeListener` 回调（异常隔离）。
   - resolve/land 失败记录到 `Failure(registryKey,id,stage,cause)`，条目不标记已落地/不进入快照、可重试、成功后清除；
     工厂只在落地时求值一次并缓存。
   - 新增 `value/isPresent/isStaged/isLanded/view(registryKey)/registryKeys/size(registryKey)/resolvedCount/landedCount/failures`
     等查询/视图 API；延迟条目在落地前不可见（直接 `register` 的值保持旧语义立即可见）。
2. **forge-shim 新增 `ForgeRegistryBridge`**：持有共享 `RegistryService<Object>`（STAGED），注入落地回调
   （写入 `BuiltInRegistries`/`NeoForgeRegistries` 对应的可写原版注册表，`containsKey` 保留平台 first-wins，
   写入后 `RegistryCallbackCompat.notifyAdd`）与冻结日志回调；`enabled()` 由系统属性
   `puzzle.platform.family.registry` 控制，**默认关闭**。
3. **委托点（仅 opt-in 开启时生效）**：
   - `DeferredRegister.register(name, supplier)` → `service.stage(registryLocation, "modid:name", supplier)`，
     返回绑定 service 的 `RegistryObject`；`onRegisterEvent` 不再重复注册；不再使用 NeoForge `Pending` 队列/`DeferredHolder`。
   - `RegistryObject.get()/isPresent()` → `service.value/isPresent`（落地前 null/false，冻结后为落地值）。
   - `RegisterEvent.Helper.register(id, value)` → `service.register(registryLocation, id, value)` 暂存。
   - `ForgeRegisterEventDriver`：每个注册表事件派发完所有 mod bus 后 `landRegistry(key)` 批量落地；
     整轮结束 `freeze()`；冻结后晚到 pass 的 `landRegistry` no-op（写入本身已在 service 抛错）。
4. **opt-in 而非默认开启**：真实模组存在生命周期晚注册等风险，先以系统属性隔离，默认启动链路逐字节保持旧行为；
   受测配置（专用服务端 `probe-registry` + `--jvm-args "-Dpuzzle.platform.family.registry=true"`）真实走完整委托路径并打印证据。
5. **探针证据（保留既有输出行）**：`probe-registry` 仍打印
   `[probe-registry] item present=true resolved=probe-registry:probe_item`，新增打印
   `family delegation=<enabled|disabled> frozen=.. staged=.. landed=.. snapshot=..` 与 `postFreezeRejected=true`（开启时），
   并在构造期重复注册同名条目验证 first-wins。
6. **测试**：新增独立单文件自测 `tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`；
   不改共享 `PlatformForgeFamilySelfTest.java` 与 `tools/kernel_gate.sh`（主代理合并后统一接入门禁）。

## 3. 验证

| 验证 | 结果 |
|---|---|
| `./build.sh` | EXIT=0 |
| `./tools/kernel_gate.sh` | EXIT=0；boundaries `violations=0 advisories=13` PASS；`[patch-rules] 35 passed, 0 failed`；`[platform-forge-family] 160 passed, 0 failed` |
| `PlatformForgeFamilyRegistrySelfTest.java` | EXIT=0；`106 passed, 0 failed` |
| conformance `probe-registry`（默认关闭，`--port 26841`） | build EXIT=0；run `pass (ok)`；`Done (7.835s)`；ERROR=0；`item present=true resolved=probe-registry:probe_item`；`family delegation=disabled frozen=false staged=0 landed=0 snapshot=0` |
| `probe-registry` 服务端（开启 `-Dpuzzle.platform.family.registry=true`） | `Done (5.751s)`；ERROR=0；`delegation enabled ... staging through RegistryService (STAGED)`；`family registry landed 1 entry for minecraft:item`；`registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0`；`item present=true resolved=probe-registry:probe_item`；`family delegation=enabled frozen=true staged=1 landed=1 snapshot=1`；`postFreezeRejected=true` |
| 默认服务端烟测（6 模组 + BoxLib，`run-test/mods-rebase`） | `SERVER_EXIT=124`（timeout 预期）；`ERROR_COUNT=0`；`Done (1.823s)`；无 `family registry` 行 |
| 边界检查 | family `registry` 包零 `net.minecraft.*`/`net.minecraftforge.*`/`net.neoforged.*` 编译期 import，无 `defineClass`；`check_boundaries.py` 0 violations |

## 4. 风险

- **开启属性后的真实模组兼容性未回归**：仅默认关闭配置跑了 6 模组 + BoxLib 烟测；开启后已有/未知模组在冻结后
  继续注册会按契约抛 `IllegalStateException`（可能使这类模组启动失败）。在完成真实模组矩阵前保持 opt-in。
- **客户端晚构造 Forge mod**：`ForgeRegisterEventDriver.fireForLateBuses` 发生在主 pass freeze 之后，
  晚构造模组的 `DeferredRegister.register` 会抛 ISE；客户端未测，默认关闭不受影响。
- **跨注册表写入时序**：在 A 注册表事件中写入已先落地注册表 B 的条目，会延迟到 `freeze()` 兜底落地而非即时写入，
  可能影响同阶段立即读取 B 注册表的模组代码。
- **旧行为差异（仅开启时）**：`DeferredRegister` 不再创建 NeoForge `DeferredHolder`、不进入 `Pending` 队列；
  落地时对新条目调用 `RegistryCallbackCompat.notifyAdd`（旧 Forge 事件直写路径不通知）。
- **`getForgeRegistry()` 仍为 null**：未建模真实 `ForgeRegistry` 包装，维持旧 shim 边界。

## 5. 遗留

1. 主代理合并后把 `PlatformForgeFamilyRegistrySelfTest.java` 接入 `tools/kernel_gate.sh`（本流未改共享门禁脚本）。
2. `tools/conformance.py run` 未透传 `--jvm-args`；若要 CI 覆盖 opt-in 探针，需在 conformance 运行器中增加
   jvm-args 选项（WS-G 正在改 `tools/conformance.py`，本流刻意未碰）。
3. 验证开启属性下的真实模组烟测/客户端启动，视结果决定是否把 Forge 注册表委托从 opt-in 翻为默认
   （并把旧 NeoForge `Pending` 镜像路径列入 P5 退役清单）。
4. `RegistryService` 尚未接入 `PlatformAdapters` / `dev.puzzle.adapter.forge`；旧路径仍为默认唯一链路（P5 清理范围）。

## 6. Round7 状态追加（2026-12-19，P4 阶段 D 切默认）

> 本节为事后追加，不改动上文 round6 决策与验证记录。细节见 [docs/round7/d-default.md](../round7/d-default.md)。

- **开关翻转为默认启用**：`ForgeRegistryBridge.enabled()` 改为 default-on——属性未设置或取值无法识别时走 family `RegistryService` 的 STAGED→land→freeze 委托路径；唯一显式退回旧路径的口子是 `-Dpuzzle.platform.family.registry=false`（旧 NeoForge Pending 队列 + 直写原版注册表），供回归/应急。
- **`RegisterEvent.getForgeRegistry()` 不再返回 null**：新增最小 `BridgeRegistry<V>` 视图（`IForgeRegistry` 子集）：读取经原版注册表并合并 family 暂存/落地条目；写入在委托启用时进 family service（冻结后写入抛 ISE），旧路径直写原版注册表。真实 Forge `ForgeRegistry` 的生命周期回调（add/bake/clear/validate/create）、快照、委托持有者与标签管理器仍未建模，视图边界见 `RegisterEvent` 类注释。
- **NeoForge `DeferredHolder` 镜像结论**：family 路径仍构造一个绑定条目、供 holder/API 对齐的 `DeferredHolder`（`RegistryObject.getHolder()` 返回它），但**不再镜像进 NeoForge Pending 队列**；中心 `flushAll()` 兜底有意不覆盖 family 暂存条目，延迟工厂只在 family 落地时求值一次。依赖 NeoForge `entries` 字段 / registrate `lateBindRegistrate` 的机制对 Forge `DeferredRegister` 仍不适用。
- **遗留限制（沿用 §4 / §5，未在本轮消除）**：客户端晚构造 Forge mod 的 `fireForLateBuses` 晚到 pass；跨注册表写入时序；family 包尚未接 `PlatformAdapters` / `dev.puzzle.adapter.forge`。

## 7. Round8 状态追加（2026-12-19，P5 清理第一批：删除旧注册表回退路径）

> 事后追加，不改上文 round6/round7 历史记录。细节见 [docs/round8/README.md](../round8/README.md)。

- **已删除**：`puzzle.platform.family.registry` 属性与 `ForgeRegistryBridge.enabled()/ENABLED_PROPERTY`；`DeferredRegister` 的 NeoForge `delegate`/`pending` 队列/`registerHolder()`/`onRegisterEvent()` 旧分支；`RegistryObject` 的 supplier 回退构造器；`RegisterEvent.Helper` 与 `BridgeRegistry` 的旧直写原版注册表分支；`ForgeRegisterEventDriver` 的禁用分支/条件判断。`DeferredRegister.register(IEventBus)` 变为空实现（源码兼容）；family STAGED→land→freeze 是唯一注册路径。
- **保留边界**：`RegisterEvent.getForgeRegistry()` 的最小 `BridgeRegistry<V>` 视图不变（`containsKey/getValue` 合并暂存/落地；`getKeys/getValues/getEntries` 仍按原版注册表迭代；无 Forge 生命周期回调/快照/委托持有者/标签管理器）；family 路径仍绑定 NeoForge `DeferredHolder` 但不入 Pending 队列；跨注册表写入时序沿用 `freeze()` 兜底。
- **回退方式**：按用户指示提前移除运行时开关；如默认路径在后续真实模组/客户端回归暴露问题，需 revert round8 提交恢复旧实现（round7 默认参数 Tier B 18 样本无回归是删除依据；本轮未重跑完整 Tier B/客户端）。
- **验证**：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` EXIT 0（465 checks / 0 failed，registry 108）；conformance build 8/8、run pass `Done (5.818s)`、verify 8/8 PASS；默认 6 模组+BoxLib 烟测 0 ERROR `Done (1.572s)`。