# Forge W2-9b 事件语义余项证据（基线 267f5cc）

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

范围：forge-shim 事件总线「生命周期 / 构建器选项 / 异常回调 / 派发快照」余项补齐。
基线分支 `longtail/forge-w2-9b`，集成 commit `267f5cc14e2ca0553482572ed33c448705a93382`。
所有改动均落在 forge-shim 与 kernel selftest 工具链，**未改共享内核 `src/main/**`**。

## 1. 盘点与取舍

仓库内没有上一轮 6 条余项的原文列表；本轮以 `docs/FORGE_COMPAT.md` §7.2 / §7.5 记载的现状为线索，
解包参考件 `eventbus-6.2.33.jar`（`/e/_puzzle-scratch/w2-9b/evtbus-ref`，`javap -p -c` 核对真实签名与字节码）
逐条核对，选出「真实缺口 + 可离线断言 + 与真实 mod 兼容相关」的项实现。

### 1.1 选中并实现

| # | 语义项 | 参考件依据（eventbus-6.2.33 字节码） | 价值 |
|---|---|---|---|
| A | 总线生命周期：`shutdown()` / `start()` / `BusBuilder.startShutdown()` 与 post 守卫 | `EventBus.shutdown` 置 `shutdown=true`；`post(Event, dispatcher)` 首句检查 `shutdown`，为真直接 `return false`，不派发任何监听器；`start()` 清标志；`BusBuilderImpl.startShutdown` 把初始 `shutdown` 传入构造器 | 真实 mod bus 关闭后事件丢弃；状态机可直接断言 |
| B | 构建器类型守卫：`checkTypesOnDispatch()` + `markerType(Class)` | `post` 中 `checkTypesOnDispatch && !baseType.isInstance(event)` 抛 `IllegalArgumentException`；`markerType` 仅接受接口，类标记抛 `IllegalArgumentException("Cannot specify a class marker type")`；默认 `baseType=Event.class`、检查关闭 | 构建器选项从空桩变为真实接线；类型误派发在派发前拦截 |
| C | 异常处理器回调参数真实化 | 派发 catch 块调 `IEventExceptionHandler.handleException(bus, event, listeners, index, throwable)`；shim 原实现传空数组、下标 0 | 自定义异常处理器能拿到真实监听器定位；consumer 与反射注解两条监听路径都覆盖 |
| D | 派发快照语义 + `@Cancelable` 父类链识别验证 | 真实总线每 post 取一次监听器数组（`ListenerList.getListeners(busID)`），派发中途增删不影响当前 post；`EventListenerHelper.hasAnnotation` 沿 `getSuperclass()` 递归 | 修正 shim 按优先级动态索引导致的中途注册泄漏；补继承识别断言 |

### 1.2 评估后未选（含理由，不预防性铺量）

| 候选 | 处置 | 理由 |
|---|---|---|
| `EventBus(IEventExceptionHandler)` / `EventBus(IEventBus, IEventExceptionHandler)` 公共构造器 | 未实现 | 参考件 6.2.33 仅有包私有构造器 + 公共 `EventBus(BusBuilderImpl)`；mod 从不直接 new 总线，全部走 `BusBuilder.builder().build()`。shim 保留无参构造与构建器接线构造器，不新增冗余构造器形状 |
| `Event.getListenerList()` / `ListenerList` 兼容 API | 未实现 | 属于总线内部监听册册/优先级数组机制；参考件 `Event.getListenerList()` 返回内部 `ListenerList`，mod 业务代码不直接调用；建模它需要整套 ListenerList 快照册册，收益低 |
| `EventBusEngine` / `IEventListenerFactory` 插件式装配 | 未实现 | 参考件中 `EventBusEngine` 是 ASM `ClassNode` 转换器，经 `ModLauncherFactory` / `ClassLoaderFactory` 生成 ASM 派发器；Puzzle 运行时没有 modlauncher/字节码转换管线，shim 用反射/MethodHandle 监听路径覆盖 mod 可见行为。此处堆一个从不被查询的 Engine 空桩属于假实现，记为残余缺口 |
| `@HasResult` 跨监听器合并 | 不改动 | 参考件字节码确认总线不合并 DENY/ALLOW：每个监听器读写可变 `result` 字段，消费方读 `getResult()` 裁决；§7.2 已记载，现有自测已覆盖 |
| `setTrackPhases` / `setPhasesToTrack` 选项 | 不接线 | 内部相位跟踪集合；shim 派发时已按优先级单调盖戳 `phase`，可观察的「MONITOR 后取消抛 `IllegalStateException`」守卫已镜像，选项不改变可观察行为 |
| 异常后是否重抛（abort dispatch） | 保留现状，记为差异 | 参考件 catch 块调完处理器后 `athrow` 重抛、中止派发；shim 保持「单监听器隔离、报告处理器后继续派发」。ForgeEvents 桥接层对每次 `post` 都包了 `try/catch(Throwable)` 保游戏循环，翻转为重抛会改变既定桥接健壮性契约；差异在 §3 诚实记录 |

## 2. 改动文件

- `forge-shim/src/net/minecraftforge/eventbus/EventBus.java`
  - 新增 `shutdown`（volatile）、`checkTypesOnDispatch`、`baseType` 字段；构造器接线构建器选项。
  - `shutdown()` 置关闭标志；`start()` 清标志；`post` 先做关闭守卫（返回 false 不派发），再做类型守卫（非 marker 实例抛 `IllegalArgumentException`）。
  - 派发前对每个优先级监听器列表做一次性快照数组；中途注册/注销不影响当前 post。
  - `Listener` 实现 `IEventListener`；失败上报携带真实监听器数组与下标，反射回退路径传空数组下标 0。
- `forge-shim/src/net/minecraftforge/eventbus/api/BusBuilder.java`
  - `Impl` 保存 `startShutdown` / `checkTypesOnDispatch` / `markerType`（默认 `Event.class`）；`startShutdown()`、`checkTypesOnDispatch()` 置位；`markerType` 拒非接口（`IllegalArgumentException("Cannot specify a class marker type")`）；`build()` 用选项构造 `EventBus`。
- `tools/kernel_selftest/PlatformForgeEventBusSemanticsSelfTest.java`（新增）
  - 28 条断言：生命周期 6、类型守卫 3、异常回调 12、派发快照 4、`@Cancelable` 继承 3。
- `tools/kernel_gate.sh`：接入新 selftest（FORGE_COMPAT 7.5）。
- `docs/FORGE_COMPAT.md`：§7.5 总线生命周期/类型守卫现状更新。

## 3. 语义 before → after

| 项 | before | after |
|---|---|---|
| 关闭/重启生命周期 | `shutdown()` / `start()` 为空 no-op；`post` 无论总线状态都派发 | `shutdown()` 后 `post` 返回 `false` 且不调用任何监听器；`start()` 后恢复派发；`BusBuilder.startShutdown()` 构建出来的总线首次 post 即被丢弃 |
| 派发类型守卫 | `checkTypesOnDispatch()` / `markerType(...)` 调用后全部忽略，不存状态 | 开启后每个事件必须是 marker 类型实例，否则派发前抛 `IllegalArgumentException`；类标记在构建期拒绝；接口标记正常派发 |
| 异常处理器参数 | `handleException(bus, event, new IEventListener[0], 0, t)`；两条监听路径不一致 | `handleException(bus, event, [listener], index, t)`；consumer lambda 与 `@SubscribeEvent` 反射监听器失败都按真实事件/下标/throwable 上报 |
| 派发快照 | 按优先级列表动态 `size()/get(i)` 迭代，派发中途新增的监听器可被当前 post 调用、注销语义随 COWAL 实时变化 | post 开始前把各优先级列表快照成数组，当前 post 看不到中途增删；下一 post 才见到新注册/已注销结果 |
| `@Cancelable` 继承 | 事件类沿父类链识别注解（实现已有，无自测断言） | 自测断言：`@Cancelable` 父类的子类 `isCancelable()==true` 且可取消；普通事件 `isCancelable()==false` |

### 自测输出（新 selftest，gate 内实跑）

```
[platform-forge-eventbus-semantics] lifecycle/builder/dispatch self-test
  -- lifecycle: shutdown/start/startShutdown
  ok   open bus dispatches listener
  ok   shut bus post returns false
  ok   shut bus invokes no listener
  ok   restarted bus dispatches again
  ok   startShutdown bus ignores first post
  ok   startShutdown bus resumes after start
  -- builder: checkTypesOnDispatch / markerType
  ok   builder rejects a class marker type
  ok   typed bus dispatches marker instance
  ok   typed bus rejects non-marker event
  -- exception handler: bus/event/array/index/throwable args
  ok   consumer listener failure reported to handler once
  ok   handler receives the bus
  ok   handler receives the event
  ok   handler receives a one-element listener array
  ok   handler receives failing listener index 0
  ok   handler receives the throwable
  ok   dispatch continues after listener failure (isolation)
  ok   reflection listener failure reported to handler
  ok   reflection handler receives event
  ok   reflection handler receives listener array
  ok   reflection handler receives index 0
  ok   reflection handler receives throwable
  -- dispatch snapshot: add/remove during post
  ok   listener added mid-dispatch is not called by the current post
  ok   mid-dispatch added listener runs on the next post
  ok   listener removed mid-dispatch still runs in the current post
  ok   removed listener does not run on the next post
  -- @Cancelable superclass-chain recognition
  ok   cancelable annotation inherited from superclass
  ok   plain event is not cancelable
  ok   inherited cancelable event cancels successfully
[platform-forge-eventbus-semantics] 28 passed, 0 failed
```

## 4. 门禁输出（2026-12-20，工作树提交前）

- `./build.sh` → EXIT 0（game jar: `run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`）
- `./tools/kernel_gate.sh` → EXIT 0，**763 checks / 0 failed**：
  - kernel-pipeline 36、patch-rules 35、kernel-mapping 44、family 169、AT SRG→Mojmap 34、
    registry 108、attachment 122、network 44、config 33、reload-listeners 4、fluid/item 106、
    eventbus-semantics 28。
- `python tools/conformance.py build` → compiled=8 skipped=0；
  `python tools/conformance.py run --timeout 180 --port 27429` → run pass（49.9s）；
  `python tools/conformance.py verify` → **pass=8 skip=0 fail=0 total=8**（probe-linkage / probe-at /
  probe-mixin / probe-lifecycle / probe-registry / probe-capability / probe-network / probe-resource 全 PASS）。
- `./pdt issues --fail-on P0` → EXIT 0（P0=0 P1=0 P2=0）。
- `./pdt audit` → EXIT 0（tools checked 86，java files scanned 1147，problems: 0）。

## 5. 残余缺口 / 诚实限制

- **EventBusEngine / IEventListenerFactory ASM 装配未建**：shim 监听路径为反射/MethodHandle，不生成字节码派发器；
  参考件的 modlauncher 服务接入、事件子类转换（`EventSubclassTransformer`）、访问转换均未建模。
- **异常后派发策略差异**：参考件 catch 处理器后重抛并中止派发；shim 保持单监听器隔离、继续派发，
  由桥接层 `try/catch(Throwable)` 兜底。若真实 mod 依赖「监听器抛错即中止后续监听」的时序，行为可能不同。
- **`Event.getListenerList()` / `ListenerList` 内部册册未暴露**：仅内部机制，未提供兼容形状。
- **类型守卫仅覆盖 `markerType.isInstance`**：参考件 `checkTypesOnDispatch` 同为该检查；泛型事件额外过滤、
  层级类型匹配沿用既有 `GenericEvent` 过滤逻辑，未在本轮扩展。
- **总线生命周期未挂接 FML 启动/关闭时序**：`shutdown()/start()` 语义可被调用，但 Puzzle 加载流程尚未在
  合适阶段关闭 mod bus；当前自测直接驱动总线状态机验证。
- conformance `probe-linkage` 的离线隔离实例调用仍受 fastutil/authlib 版本错配与无廉价构造器阻碍（既有 §7.1 限制），
  本轮未触及；verify 8/8 基于服务端探针构造/往返断言。
