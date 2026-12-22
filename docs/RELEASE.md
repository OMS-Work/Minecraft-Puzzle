# Minecraft Puzzle 0.1.0 — 发布说明与运行指南

> **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Minecraft Puzzle 是一个从零实现的 Minecraft 1.21.1 模组加载器：内核原生承载 Fabric / NeoForge
模组与自有 PulMod 格式（`.PulMod`，兼容旧 `.jar`），不依赖官方加载器，也不修改模组文件。

## 运行要求

- Minecraft 1.21.1（服务端或客户端）。
- JDK 21 起步（`build.sh` 与启动器默认使用 21）。
- 首次运行会生成去混淆的游戏 jar（约 4–8 秒，之后走缓存）。
- 某个模组需要更高 Java 版本时，日志会打印 `JDK VERSION MISMATCH`；
  安装新 JDK 后用 `PUZZLE_JAVA_HOME=/path/to/jdk ./puzzle`（或
  `JAVA_HOME=... python3 tools/mod_matrix.py pack ...`）指定运行时。

## 构建

```bash
python3 tools/fetch_libs.py   # 下载 libs/ 第三方依赖（不随仓库提交）
./build.sh                    # macOS / Linux 构建
./check.sh                    # 构建 + 跑基线检查
```

```powershell
.\build.ps1                   # Windows PowerShell 构建，无需 Git Bash
.\check.ps1
```

## 快速启动

```bash
./puzzle --target server --game-dir run-test --accept-eula
./puzzle --target client --game-dir run-test
```

模组放入游戏的 `mods/` 目录（Fabric `.jar`、NeoForge `.jar`、PulMod `.PulMod` 均可）。

## 生态矩阵验证

```bash
python3 tools/mod_matrix.py pack --loader mixed            # 服务端
python3 tools/mod_matrix.py pack --loader mixed --client   # 客户端
```

矩阵结果写入 `matrix/pack-server.json` / `matrix/pack-client.json`；
隔离清单在 `matrix/quarantine*.txt`。

当前矩阵验证以日志里的 `[Puzzle] mod-summary discovered=X initialized=Y failed=Z` 为准；旧版报告把 `descriptors.size()` 记成 loaded，因而出现过“361 loaded / 0 failed”的误导统计，`matrix/` 测试数据不随仓库分发，需用 `tools/mod_matrix.py` 自行生成。

这些数字只说明抽样矩阵能启动，**不代表 Minecraft Puzzle 已经做好**。真实整合包仍会有模组初始化失败、事件监听/订阅失败和 Mixin 兼容问题。

## 参考镜像回归（RIR）

```bash
python3 tools/reference_check.py --only matrix-server,matrix-client,mod-integrity,world
```

RIR 目前 11/11 场景通过（含服务端/客户端矩阵、单机进世界、`mod-integrity`、`mod-duplicates` 等；`matrix/` 数据需自行生成）。
`mod-integrity` 会对 `matrix/mods/**/*.jar` 做 SHA-256 校验，确认模组文件未被修改。

## 已知限制（开发中，未完成）

- **Forge / NeoForge**：最小闭环与 family shim 已覆盖事件总线、注册表、Capability、网络、配置等，但仍未覆盖完整 Forge/NeoForge API，真实模组仍会遇到缺类、缺方法和事件缺口。
- **真实整合包**：2026-12-20 本地 27 模组三加载器混合包服务端可启动；但带真实 `fabric-api` jar 会因 `RegistryEntryAddedCallback` 空 stub 报 `NoSuchMethodError`，`c2me` / `lithium` 仍受 `ChunkHolder.currentlyLoading` 字段缺失影响。
- Mixin 集成基于上游 Mixin 0.8.7 + MixinExtras，自研 native 注入器仅作备用路线：部分 mod 的 mixin 未命中或只部分生效，一些行为靠运行时 compat 兜底。
- 多人游戏连接仍不完整：跨进程 SocketTransport 已验证，真实 MC Netty 连接尚未桥接；单机进世界已验证。
- 只验证了 Minecraft 1.21.1 + JDK 21+；其它版本/环境未支持。
- 未做：版本区间与依赖冲突解决、完整配置系统、长时间稳定性测试。
- 矩阵测试数据（`matrix/`）不随仓库分发；历史隔离项与排查记录见 `docs/MATRIX.md`。

## 产物

- `build/puzzle.jar`：加载器本体；
- `puzzle`：启动脚本（默认 JDK 21，可覆盖）；
- `libs/`：运行时依赖；
- `docs/`：架构、兼容性、矩阵、RIR 文档；
- `demo-mod/`：示例模组（demo / mixin / Fabric / NeoForge）。
- `LICENSE` / `NOTICE.md`：Apache-2.0 与第三方声明（Copyright (C) 2026 OMS Work!）；旧版本 AGPL + 商业许可说明见 `COMMERCIAL.md`。

