# Conformance 探针与回归矩阵（方案 §8.2 / §8.3）

本目录只承载 conformance 产物：Tier A 最小探针 mod 集、Tier B 真实模组回归清单与报告。
编译/打包产物落在 `conformance/build/`，不写入主构建 `build/`。

## 目录

- `tier-a/<probe>/` — 8 个独立探针：`src/`、加载器元数据（`META-INF/mods.toml` 或 `puzzle.mod.json`）、`probe.json` 期望断言。
- `tier-a/manifest.json` — 探针汇总（状态、blockedBy 缺失符号、契约）。
- `tier-b/manifest.json` — 网络探测结论 + 清单（下载来源或本地回退，只读引用 `run-test/mods`）。
- `build/classes/`、`build/mods/` — 每探针编译产物与打包 jar。
- `build-status.json` — build 子命令汇总（compiled / skipped + 缺失符号）。
- `report.json` — Tier A + Tier B + 运行期汇总。
- `matrix-report.json` — Tier B 逐 mod 启动矩阵（未启动时为 SKIP 并附命令）。

## 命令

```bash
# 编译并打包 Tier A 探针到 conformance/build/mods
python3 tools/conformance.py build
python3 tools/conformance.py build --probe probe-mixin

# 以 --mods conformance/build/mods 启动服务端；环境缺失时记录 SKIP，不伪造 PASS
python3 tools/conformance.py run --timeout 90

# 汇总 report.json
python3 tools/conformance.py report

# Tier B 矩阵：探测网络、解析/下载 §8.3 真实 mod（失败回退本地清单），逐 mod 出矩阵
python3 tools/conformance.py matrix
python3 tools/conformance.py matrix --boot   # 仅在完整环境中真实逐 mod 启动
```

bash 包装：`./tools/conformance.sh <子命令> [选项]`。

## JDK / 依赖解析

- JDK 21：`PUZZLE_JAVA_HOME` → `D:\forge\runtime\jdk-21.0.9+10` → `JAVA_HOME` → `PUZZLE_JDK_ROOTS`。
- game jar：`PUZZLE_META/.puzzle/game/minecraft-1.21.1-mojmap.jar`，回退 `matrix/packs/...` 与 `run-test/.puzzle/game/`。
- classpath：`build/classes`（已编译 shim）+ `libs/*.jar` + game jar + 可选 libraries 目录。

## 离线打补丁 game jar（probe-linkage 编译路径）

- 工具驱动：`conformance/tools/dev/puzzle/conformance/tools/PatchGameJar.java`，对 plain mojmap game jar 顺序套用 `dev.puzzle.kernel.patch.PatchRules.transformers()` 五条规则，产出 `conformance/build/minecraft-1.21.1-patched.jar`（生成物，不入库；可由驱动重新生成）。
- `probe-linkage` 编译时用该 patched jar 替换 plain game jar；注入成员（KeyMapping 8 构造器 + 10 方法、CommandSourceStack#getUnsidedLevel、EntityType#getTags、BucketItem#getFluid、GuiGraphics 两个 drawString 重载）在编译类路径上可见。

## Forge network shim 骨架（probe-network）

- 骨架源码：`forge-shim/src/net/minecraftforge/network/`（`NetworkRegistry`、`SimpleChannel`），按 Forge 1.21.1 常见 API 形状提供 `ChannelBuilder.named(...).networkProtocolVersion(...).clientAcceptedVersions(...).serverAcceptedVersions(...).simpleChannel()` 与频道名/协议版本访问器。
- 方法体为最小实现 / no-op；消息编解码、收发订阅与负载往返尚未桥接，**运行期未验证**（`probe.json` 的 `runtimeCheck.status = "unverified"`）。
- 私有验证编译到 `build_verify_conf/shimclasses`（不进共享 `build/classes`）；该目录结束前清理。

## 运行期链接检查（probe-linkage）

- 检查驱动：`conformance/tools/dev/puzzle/conformance/tools/RuntimeLinkageCheck.java`，在隔离类加载器（系统类加载器，patched jar 排在 plain jar 之前）上反射解析 5 个目标类的注入成员；可廉价构造的实例逐方法隔离调用，依赖引擎状态的仅解析并记 skipped。
- 本轮结论（如实记录，不计 PASS）：5 个目标类的注入成员在已加载类上**解析成功**；实例调用因离线依赖版本错配受阻——本地缓存为 1.21.10 风味的 authlib 7.0.61 / fastutil 8.5.15，与本仓库 1.21.1 game jar 链接不一致（`NoSuchMethodError: GameProfile.getId()`、`Int2ObjectMap.computeIfAbsent`）；CommandSourceStack/GuiGraphics 无廉价构造器，仅解析。未走 GameClassLoader / TransformPipeline 管线，未启动服务端。
- 工具原始退出码 1（`runtimeCheck.rawStatus = "fail"`）；`build-status.json` / `report.json` 留存逐类 `resolved` / `invoked` / `failedCalls` / `error` 原文。后续若要通过调用断言，需补齐与 1.21.1 匹配的完整依赖集。

## 探针状态约定

| 状态 | 含义 |
| --- | --- |
| compiled | 骨架源码通过 javac 并已打包 |
| skeleton | 编译通过，运行期断言需完整环境验证 |
| blocked / skipped | 所需 shim 或原版补丁符号缺失；`probe.json` 的 `blockedBy` 与 build-status 记录具体符号，不使整套构建失败 |

## 本轮构建结果

- Tier A：`compiled=8 skipped=0`（`probe-linkage`、`probe-network` 由 blocked 转为 compiled 骨架；其余 6 探针维持 skeleton）。
- 运行期断言：`probe-linkage` 解析通过、调用离线受阻（见上节）；`probe-network` 运行期未验证。

## 遗留

- 运行期启动需 Git Bash/MSYS2 或完整服务端环境；当前环境仅 WSL bash，`run` 记录 SKIP。
- §8.3 下载受 CDN 限速影响，失败项已在 manifest 记录；本地清单为只读回退。
- 让 `probe-linkage` 实例调用通过，需补齐与 1.21.1 匹配的完整运行依赖集（当前离线缓存与 1.21.10 错配）。
