# Changelog

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍是早期开发中的原型，功能不完整、已知问题较多，请勿用于日常游玩。以下为开发过程快照，部分数字/结论已过期；最新状态见 README 与 docs/MATRIX.md。

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

## 0.1.0 — 首个可交付版本

### 加载与运行时

- 两阶段启动（`Launch` 安装/去混淆 → `Bootstrap` 类加载/模组），服务端与客户端均验证。
- Fabric 适配器：intermediary → Mojmap 重映射（内容寻址缓存）、注解/refmap/描述符/indy 重写、
  Access Widener v1/v2、Mixin 0.8.7 + MixinExtras。
- NeoForge 适配器与 shim：事件总线、`DeferredRegister`、动态注册表、config、loot、网络等。
- 运行时补丁管线统一为 `CompatPatches.apply`（类加载器与 Mixin 服务共用同一顺序）。
- 现代 JDK 诊断：启动打印运行时版本；类版本不匹配时输出 `JDK VERSION MISMATCH` 横幅与修复方式。

### 兼容性（模组矩阵，mixed 包）

- PulMod 原生模组格式：`.PulMod` 归档后缀（兼容旧 `.jar`），元数据 `META-INF/puzzle.mod.json`。
- 服务端 / 客户端：361 个模组加载，**0 失败**，`booted=True`。
- 参考镜像回归（RIR）：11/11 场景通过（含 `matrix-server` / `matrix-client` / `mod-integrity` / `world`）。
- 单机进入世界验证通过；模组文件只读（SHA-256 校验）。

### 已知限制

- Forge 仅识别与解释，不加载。
- 隔离项：`lithostitched`、`netherportalfix`（共有）；`BadOptimizations`、`embeddium`、
  `handcrafted`、`indium`（客户端）。
- 多人游戏连接仍不完整；单机进世界已验证。

### 工具

- `tools/mod_matrix.py`：混合加载器模组矩阵（服务端/客户端、隔离、报告）。
- `tools/reference_check.py`：RIR 场景、基线更新、挂起诊断。
- `tools/package.py`：生成 `dist/Puzzle-<version>/` 与 zip。
