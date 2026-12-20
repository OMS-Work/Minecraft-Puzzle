# 贡献指南（Puzzle）

> 本项目为 WIP / 实验性 loader，未达到日常游玩可用状态；许可证为 Apache-2.0，见 `LICENSE`。
> 提交前请完整过一遍“门禁与必跑检查”一节。

## 1. 环境要求

- JDK 21（用 `PUZZLE_JAVA_HOME` 指向本机 JDK 21 安装目录）。
- Python 3（`tools/conformance.py`、`tools/reference_check.py`、`tools/mod_matrix.py` 等）。
- Git Bash（Windows 上通常为 `C:\Program Files\Git\bin\bash.exe`，门禁脚本为 bash）。
- 运行期元数据：`PUZZLE_META` 指向本机 `.minecraft`，`PUZZLE_VERSION_JSON` 指向 1.21.1 版本 JSON；libraries 从 `$PUZZLE_META/libraries` 解析。

## 2. 代码布局

| 目录 | 职责 | 边界 |
|---|---|---|
| `src/main/java/dev/puzzle/kernel/**` | 内核：流水线、补丁规则、映射、SPI、事件、注册表/服务抽象 | **禁止**出现平台/原版类型（I1）；`defineClass` 只能在 `GameClassLoader`（I2） |
| `src/main/java/dev/puzzle/adapter/**` | 平台适配器：Fabric / Forge / NeoForge 适配 | 平台类型只允许出现在本层 |
| `src/main/java/dev/puzzle/platform/**` | Forge/NeoForge 家族骨架：profile、总线、AT 门面 | 零平台类型 import，经 SPI 交互（ADR-0004） |
| `src/main/java/dev/puzzle/compat/**` | 逐类兼容补丁（PatchTransformer） | 退役规划见 `docs/P5_CLEANUP_PLAN.md` |
| `forge-shim/`、`neoforge-shim/`、`fabric-api-shim/`、`plus-shim/` | 平台包名垫片 | 不承载内核规则 |
| `tools/` | 门禁、自测、探针、矩阵、PDT 审计工具 | 见“受保护文件” |
| `conformance/` | 探针产物、矩阵报告、Tier A/B 结果 | 构建产物在 `conformance/build/`（忽略区） |

## 3. 构建与必跑检查

### 3.1 构建

```bash
./build.sh
```

环境变量：`PUZZLE_JAVA_HOME`、`PUZZLE_META`、`PUZZLE_VERSION_JSON`（见 `build.sh` 头注释）。

### 3.2 内核门禁（G1 + G2）

```bash
./tools/kernel_gate.sh
```

内部依次执行：
1. `python tools/check_boundaries.py` —— I1/I2 边界扫描（kernel 零平台/原版类型；`defineClass` 仅限 `GameClassLoader`）；
2. `KernelPipelineSelfTest`（管线自测）；
3. `PatchRulesSelfTest`（补丁规则自测）；
4. `KernelMappingSelfTest`（映射自测）；
5. `PlatformForgeFamilySelfTest`（家族 profile / 总线 / AT 自测）。

门禁退出码非 0 不得提交。

### 3.3 参考图 / 探针检查

```bash
./check.sh                      # 构建 + 内核门禁 + PDT 审计 + reference_check.py
python tools/conformance.py run --timeout 75   # Tier A 探针服务端启动矩阵
python tools/conformance.py report            # 汇总 report.json / linkage-report.json
python tools/mod_matrix.py                    # 模组矩阵清单与链接审计
```

### 3.4 Tier B 真实模组回归

隔离目录逐模组启动（独立 game-dir、独立端口）：

```bash
./puzzle --target server \
  --game-dir <隔离目录> --mods <模组目录> \
  --version-json "$PUZZLE_VERSION_JSON" \
  --libraries-dir "$PUZZLE_META/libraries" --accept-eula
```

- 信号：`Done (` = 服务端进入世界；`initialised <modId>` / 注册事件投递 = 模组构造成功；`clientSideOnly` 跳过不计失败；`mod <id> failed` 记构造失败并归因。
- 结果写入 `conformance/matrix-report.json` 的 `tier_b_round6` 块，并在 `docs/round6/` 出报告。

## 4. 边界不变量（提交前自查）

- **I1 内核零平台类型**：`net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` / `net.fabricmc.*` / `dev.architectury.*` 不得出现在 `kernel/**`。
- **I2 类加载隔离**：`defineClass()` 只允许在 `boot/GameClassLoader.java`。
- **I3 映射集中**：命名空间与重映射规则只存在于 kernel-mapping；适配器不内置翻译算法。
- **I4 总线不硬映射**：内核只发内核生命周期事件；平台总线由适配器自行实现，不做一元总线硬映射。
- **I5 可重放**：同一输入两次变换字节一致；归因/缓存键含平台与管线快照哈希。
- **I6 结论认实测**：兼容性结论只认真实 mod 启动回归 + 链接审计，不以“API 类都在”为通过依据。

新增平台规则以 `ClassTransformer` 接入流水线（声明 `stage/priority/owner`），禁止适配器自行类加载或改写字节。

## 5. 文件头规范

新增源码文件沿用现有 Apache-2.0 头：

```java
/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
```

脚本/工具文件头参照 `tools/check_boundaries.py` 首三行版权与免责声明。

## 6. 受保护文件（不得修改）

以下文件由维护者统一维护，贡献分支**不得改动**：

- `tools/kernel_gate.sh`（门禁编排）；
- 内核自测套件 `tools/kernel_selftest/*SelfTest.java`（断言基线）；
- `tools/conformance.py` 及其 `tools/conformance/` 包（探针/矩阵口径）；
- `docs/HANDOVER.md`（交接记录）与已发布的落地报告；
- `tools/pdt-go/audit.go`（PDT 审计规则）。

如认为上述文件需要调整，先在 issue/交接说明中提出，由维护者统一修改。

## 7. 兼容开关登记

所有 `-Dpuzzle.*` 系统属性必须在 `docs/COMPAT_SWITCHES.md` 登记：属性名、默认值、作用、涉及类、退役条件。新增开关不得未登记入生产代码；翻改既有开关默认值属于行为变更，必须重跑 G2 + Tier A/Tier B 回归。

## 8. 提交与分支

- 工作在独立 git worktree 内进行；不要直接改主仓库工作区。
- 提交信息说明：改了哪一层、对应哪个 ADR/不变量、门禁与回归结果。
- 贡献分支默认不 push；需要远端协作时由维护者确认。
- 大文件（mod jar、运行日志、构建产物）放入 git 忽略区（`run-test/`、`matrix/`、`conformance/build/`、`build/`），不入库。
