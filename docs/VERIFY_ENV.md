# 验证环境要求（Minecraft Puzzle）

> **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

矩阵与参考套件会同时启动多个模组服务端/客户端，对磁盘 IO、内存和 CPU 都比较敏感。

## 推荐布局

1. 仓库与运行目录放在本地 SSD，避免放在 iCloud、OneDrive 等同步目录，否则同步进程会抢占 IO，导致启动和矩阵测试超时。
2. 可选：把生成物迁到本地临时盘并软链，不改源码位置：
   ```bash
   tools/localize_workspace.sh            # build/ 与 matrix/packs/ -> /tmp/puzzle-local
   tools/localize_workspace.sh --revert
   ```
   Windows PowerShell 对应入口为 `tools/localize_workspace.ps1`。
3. 重跑前确认机器空闲，并关闭其他构建、模拟器或大型游戏进程；客户端自动验证可用 `-Dpuzzle.offscreen=true` 走离屏模式。

## 工具链

- JDK 21（`PUZZLE_JAVA_HOME` 或 `PUZZLE_JDK_ROOTS` 指定；构建优先使用 JDK 21）。
- Python 3（`PUZZLE_PYTHON` 可指定解释器）。
- Go（`pdt` 会自动增量构建 `build/pdt/` 下的二进制）。
- macOS / Linux 使用 `.sh` 入口；Windows PowerShell 使用 `.ps1` 入口，无需 Git Bash。

## 验收命令

```bash
# macOS / Linux
./build.sh
./pdt matrix
./pdt matrix --client
python3 tools/reference_check.py
./pdt package
```

```powershell
# Windows PowerShell
.\build.ps1
.\pdt.ps1 matrix
.\pdt.ps1 matrix --client
.\check.ps1
```