# 验证环境要求（Minecraft Puzzle）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Minecraft Puzzle 的矩阵/参考套件会同时启动 388 模组的服务端与客户端，对磁盘 IO 极其敏感。
项目当前位于 iCloud 同步目录（`~/Documents/Puzzle`），在 macOS 上会与
`fileproviderd` / `bird` / Spotlight 抢 IO，导致启动时间从 ~35s 恶化到 900s+，
RIR 的固定阈值（image 128s、matrix 300s 等）会被判超时失败。

## 推荐布局

1. 把仓库移出 iCloud 同步目录，例如：
   ```bash
   rsync -a ~/Documents/Puzzle/ ~/Puzzle/
   cd ~/Puzzle && ./build.sh && ./pdt matrix --client
   ```
2. 或者把生成物放到本地盘并软链（不改源码位置，一条命令）：
   ```bash
   tools/localize_workspace.sh            # build/ 与 matrix/packs/ -> /tmp/puzzle-local 并软链
   tools/localize_workspace.sh --revert   # 需要时搬回
   ```
3. 重跑前确认机器空闲：
   ```bash
   uptime            # load < 6 再跑
   ps aux | sort -nrk3 | head -5   # fileproviderd/bird 不应长期 > 50%
   ```

## 验收命令

```bash
./build.sh
./pdt matrix                 # 服务端：booted=True, failed=0
./pdt matrix --client        # 客户端：booted=True, failed=0
python3 tools/reference_check.py   # RIR 11/11
./pdt package                # dist/Puzzle-0.1.0.zip
```
