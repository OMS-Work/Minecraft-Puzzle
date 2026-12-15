# PDT — Puzzle Development Tool

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

`./pdt` 是开发流程的统一入口。**RIR（Reference Image Runtime）是独立组件**，
不通过 PDT 调用；RIR 的用法见 [REFERENCE.md](REFERENCE.md)。

## 子命令

| 命令 | 作用 |
|---|---|
| `./pdt pick --limit 15 --copy` | 从本机 Modrinth 等外部池按 1.21.1 元数据抽选模组，去掉矩阵已有 id，可复制进 `matrix/mods/<platform>/` |
| `./pdt matrix [--client] [--timeout 300]` | 跑 mixed 加载矩阵（服务端/客户端），结果写 `matrix/pack-*.json` |
| `./pdt issues` | 把最近一次矩阵失败收集成 `matrix/issues.json` 与 `matrix/issues.md`（含根因，先登记不修复） |
| `./pdt package` | 生成 `dist/Puzzle-<version>/` 与 zip（带内容校验） |
| `./pdt audit` | 轻量代码体检：Python 语法、compat 补丁重复注册、未引用 compat 类、未使用 import |
| `./pdt status` | 汇总双端矩阵结果、问题数量、发布包状态 |

## 建议的轮次流程

```bash
./pdt pick --limit 15 --copy     # 抽新模组
./pdt matrix                     # 服务端
./pdt matrix --client            # 客户端
./pdt issues                     # 登记问题（攒批，不逐项修）
./pdt audit                      # 代码体检
```

修复批次完成后，再独立运行 RIR：

```bash
python3 tools/reference_check.py --only matrix-server,matrix-client,mod-integrity,world
```

## 产物

- `matrix/issues.json` / `matrix/issues.md`：问题账本（按 side / mod / 类型 / 根因）；
- `matrix/audit.md`：代码体检报告；
- `matrix/pack-server.json` / `matrix/pack-client.json`：矩阵结果；
- `dist/Puzzle-<version>.zip`：发布包。


## 开发期静音

PDT 启动的客户端会设置 `PUZZLE_DEV=1`，加载器据此在启动前把 `options.txt` 中所有
`soundCategory_*` 写为 `0.0`（仅开发运行，发布版直接 `./puzzle` 不受影响）。


### `./pdt missing`

扫描 `matrix/mods` 中所有 class 的常量池，列出被引用但 Puzzle/游戏 jar 未提供的
NeoForge / Forge / Architectury / ComputerCraft API 类，输出：

- `matrix/missing-apis.md`：按引用它的模组数量排序的清单；
- `matrix/missing-apis.json`：机器可读版本。

用途：不再靠逐个失败试错，直接看到“哪些 API 面还没覆盖、被多少模组依赖”。
注意：Forge 专属包（`net/minecraftforge/*`）属于已知不支持面，主要关注
`net/neoforged/*` 的缺口。


### 从 Modrinth 扩充矩阵

本地模组池抽尽后，用 `tools/fetch_mods.py` 从 Modrinth 拉取热门 1.21.1 模组：

```bash
python3 tools/fetch_mods.py --loader neoforge --limit 10
python3 tools/fetch_mods.py --loader fabric --limit 10
```

- 自动跳过矩阵中已存在的 mod id；
- 按 `downloads` 排序取 1.21.1 对应 loader 的最新版本；
- 下载到 `matrix/mods/<loader>/`，随后照常 `./pdt matrix` / `./pdt issues`。

注意：同一 mod 的 Fabric 与 NeoForge 变体不要同时保留（类签名可能不同），
保留与运行平台一致的一份即可。
