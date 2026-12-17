# PDT — Puzzle Development Tool

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

`./pdt` 是开发流程的统一入口，**已用 Go 重写**（源码在 `tools/pdt-go/`）。
`pdt` 包装脚本会自动检测平台并增量编译到 `build/pdt/pdt-<os>-<arch>[.exe]`；
发布包内置 `tools/bin/` 预编译二进制。**RIR（Reference Image Runtime）是独立组件**，
不通过 PDT 调用；RIR 的用法见 [REFERENCE.md](REFERENCE.md)。

## 子命令

| 命令 | 作用 |
|---|---|
| `./pdt pick --limit 15 --copy` | 从本机 Modrinth 等外部池按 1.21.1 元数据抽选模组，去掉矩阵已有 id，可复制进 `matrix/mods/<platform>/` |
| `./pdt matrix [--client] [--timeout 300] [--loader mixed\|all\|fabric\|neoforge\|forge] [--mods DIR] [--game-dir DIR]` | 跑加载矩阵（服务端/客户端），结果写 `matrix/pack-*.json`；无 jar 时非零退出，可用 `--mods run-mixed/mods --game-dir run-mixed` 直接复用现有整合包 |
| `./pdt issues [--log FILE] [--dir DIR] [--min P0\|P1\|P2] [--out DIR] [--json] [--md] [--fail-on none\|P0\|P1\|P2] [--quiet]` | 扫描完整服务端/客户端日志，按侧/模组/类型聚合 P0/P1/P2 并写 `matrix/issues.json` 与 `matrix/issues.md`；`--fail-on` 用于脚本门禁 |
| `./pdt missing [--mods DIR] [--game-jar JAR] [--limit N]` | 扫描模组常量池，列出 Puzzle/游戏 jar 缺失的 API 类；默认在 `matrix/mods` 不存在时回退 `run-mixed/mods`，目录缺失会报错 |
| `./pdt package` | 生成 `dist/Puzzle-<version>/` 与 zip（带 Go 二进制与内容校验） |
| `./pdt audit` | 代码体检：Go gofmt / go vet、compat 补丁重复注册、未引用 compat 类、注册类缺源、未使用 import |
| `./pdt status` | 汇总双端矩阵结果、问题唯一条数与 P0/P1/P2 事件数、发布包状态 |

## `issues` 检查范围

不再只匹配 `mod <id> failed in ...`，而是按规则识别并去重聚合：

- **P0**：模组初始化失败、事件监听/订阅失败（带 `Caused by`）、枚举扩展失败、类链接错误
  （`NoClassDefFoundError` / `NoSuchMethodError` / `NoSuchFieldError` / `LinkageError`）、
  注册失败。
- **P1**：DataFixer 缺失（按 `<entity>` 聚合）、着色器编译/创建失败（按 shader namespace 归属模组）、
  标签缺失警告、数据包/配方/注册表解析失败、其它 ERROR。
- **P2**：`Can't keep up!` 卡顿（保留实际落后 ms/ticks）、启动耗时（`Done (...)`、
  `Dedicated server took ...`）、blockstate/model 变体缺失与缺失贴图（按资源/base model 聚合并带 mod）、
  Mixin / Loader 警告（AW 未应用按模板、数量归一）、缺失翻译等本地资源 WARN、外部网络失败、
  其它 WARN。

问题条目包含 `side`（client/server，从文件名或日志内容推断）、`mod`（从命名空间/资源 ID 提取）、
`category`、`message` 聚合键、`count`、`samples`、`files`、`first_seen`。`--fail-on P0` 等在存在
对应级别时返回非零，可直接接入 CI / `check.sh`。

示例：

```bash
./pdt issues --log "C:\Users\Administrator\AppData\Local\Temp\puzzle-mixed6.log" --min P2
./pdt issues --dir run-mixed
./pdt issues --log run-mixed/logs/latest.log --json --no-write
./pdt issues --fail-on P0 --quiet
./pdt matrix --mods run-mixed/mods --game-dir run-mixed --timeout 300
```

未指定 `--log` / `--dir` 时自动扫描 `matrix/packs/*/{server,client}.log`、
`run-*/logs/latest.log`、`logs/latest.log`。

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

扫描 `matrix/mods`（不存在时回退 `run-mixed/mods`，显式 `--mods` 缺失则报错）中所有 class 的常量池，列出被引用但 Puzzle/游戏 jar 未提供的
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
