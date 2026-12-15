# 原生执行（Native Parity）路线

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

目标不是"能加载"，而是**模组察觉不到加载器被换过**：链接、生命周期、行为语义、Mixin、网络、
工具链六个维度都与原加载器一致。这是一个多阶段的工程，不是一次适配。

## 一、规模（本机 API jar 实测，不是估算）

| 生态 | 类数量 | 组成 |
|---|---:|---|
| NeoForge 21.1.264 | 1,495 | `neoforge/client` 428、`common` 356、`event` 278、`network` 110、`registries` 88… |
| Fabric API（Forgified，45 个模块） | 2,141 | 含 785 个 loader 内部类；最大的模块：networking 130、transfer 120、lifecycle 73、rendering 73 |
| Fabric Loader API | 43 | `net.fabricmc.loader.api` 36 + `net.fabricmc.api` 7 |

也就是说，"原生"意味着对齐 **约 3,600 个类** 的签名与行为，外加补丁与 mixin 语义。

## 二、当前基线（对 92 个 jar 的 NeoForge 整合包，离线扫描）

```
total missing API references: 19,563
linkage coverage: 26,046/45,609 = 57.1%
no missing API refs: 7/92
```

这个 25.2% 是"链接层"覆盖率：类存在、能解析。它不代表行为正确，但它是所有后续工作的前置条件。

## 三、六个维度与验收

| 维度 | 含义 | 验收方式 |
|---|---|---|
| 1. 链接 | 类/方法/字段存在，签名一致 | `compat_scan` 覆盖率上升、无 `NoClassDefFoundError` |
| 2. 生命周期 | 入口点、事件顺序、注册窗口与原加载器一致 | Reference 场景 + 真实模组日志顺序比对 |
| 3. 行为语义 | `DeferredRegister` 返回值、事件取消、配置热加载等 | 单元场景：同一模组在两个加载器下行为一致 |
| 4. Mixin/AW/refmap | 注解改写、访问拓宽、mixin 配置语义 | 真实模组 mixin 生效且无注入错误 |
| 5. 网络 | payload 注册/收发、双向、配置阶段 | 双端场景：`sent`/`received` 日志 |
| 6. 工具链 | 数据生成、配置界面、调试命令 | 示例模组工程可直接构建运行 |

## 四、阶段计划（每阶段都有数字门槛）

- **P1 链接层**：`Dist`、`OnlyIn`、`DeferredHolder`、`IPayloadContext` ✅ 已完成
- **P2 Deferred 家族与配置**：`DeferredItem`/`DeferredBlock`/`DeferredHolder` ✅；
  `ModConfigSpec`/`ModConfig`/`ModContainer` ✅（内存值，文件持久化待做）
- **P3 注册与能力**：`FluidStack`、`IItemHandler`、`ItemStackHandler`、`IFluidHandler` ✅ 基础类；
  `BlockCapability` 与能力注册表待做
- **P4 网络**：`PayloadRegistrar`、`RegisterPayloadHandlersEvent`、`IPayloadHandler` ✅ 注册与客户端分发；
  配置阶段 payload 待做
- **P5 生命周期 parity**：事件顺序、`FMLCommonSetupEvent` 等阶段事件
- **P6 Mixin/AW parity**：访问拓宽、mixin 插件、refmap 边界情况
- **P7 工具链**：数据生成、配置 UI、迁移工具与文档

每阶段结束必须同时满足：

1. `compat_scan` 覆盖率上升且不回退（`--max-missing` 预算）；
2. Reference 5/5 不回归；
3. 至少一个真实模组从"失败"变为"初始化成功"。

## 五、现实约束（必须写下来）

- 上游 API 每个 Minecraft 小版本都会变，parity 需要持续同步；
- 行为 parity 不能只靠类签名，需要真实模组矩阵（每个模块至少 2–3 个样本）；
- 单人单轮无法完成；但**每一轮都可以让覆盖率与真实模组通过数上升**，这是可验证的进度。

## 六、"改变社区"的可行性

技术之外还需要：稳定的 API 承诺、迁移文档、模组作者的测试反馈、以及一个不绑死单一启动器的分发方式。
Minecraft Puzzle 的适配器架构允许这些生态共存，但生态采纳只能靠长期可靠性积累，不能靠声明。
