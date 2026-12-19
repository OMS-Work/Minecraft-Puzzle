# ADR-0010：Mixin 注入差分口径与 G4 真实目标探针

- 状态：已接受（2026-12-19，Round 6 / P3 收尾轮）
- 适用范围：`tools/mixin_gate/**`（G4 差分 harness、上游初始化探针、报告）、`conformance/tier-a/probe-mixin/**`（注解族覆盖探针）；不改动 `dev.puzzle.mixin` 生产路径、内核变换流水线既有接线
- 依据：ADR-0002《Mixin 引擎决策门》§4 G4 差分测试；《Forge 块路线纠正与重构方案》§5 P3
- 关联：[ADR-0002](0002-mixin-engine.md) 引擎 SPI 隔离层；`docs/round6/p3-mixin-diff.md` 本轮验证记录

## 1. 背景

ADR-0002 落地了内核 Mixin SPI（`IMixinEngine` / `UpstreamMixinEngine` / `SelfMixinEngine` / `MixinEngines`），但四道门中的 G4 差分测试最初只是对 ASM 现场合成的空壳类做 passthrough：注解族结论来自静态矩阵，目标字节码不是真实游戏类，双引擎输出无可比对的结构内容。

与此同时，Tier A 的 `probe-mixin` 探针在 Mixin 0.8.7 下批量注入失败：注入点指向不存在的方法调用/字段/重载，`@Overwrite` 与同方法其他注入器争用，`@Share` 类型不符，初始化器误入 mixin 归属包。

## 2. 决策

1. **G4 差分以真实原版类字节码为目标**：从反混淆游戏 jar 读取 `net.minecraft.util.Mth`、`net.minecraft.world.level.block.state.BlockState` 等真实类字节码，分别经上游与自研适配器实际 `transformClassBytes`，再用 ASM 做结构等价比较（类/方法/字段签名集合、指令计数与差值、新增/移除成员）。
2. **状态口径保持诚实，不伪造通过**：离线 harness 未绑定 `GameClassLoader`、未注册 mod mixin 配置，注入器匹配不在此 exercise；真实目标上的变换一律记录 `passthrough` 并注明「离线未注册配置」，不得把 passthrough 解读为注入成功。自研适配器在离线槽位镜像同一上游 transformer，自有原生注入器未实现，对应能力按 unsupported 记录。
3. **默认引擎路线不变**：缺省仍为上游 `upstream`；`self/legacy/experimental/puzzle` 仅为实验回退。本轮只补强探针与差分口径，不替换生产调用点。
4. **注解族覆盖以真实指令为准**：`probe-mixin` 每个注入点都必须落在 1.21.1 Mojmap 字节码真实存在的方法/字段/调用点上；同一调用点不被多个注入器争用；`@Share` 必须使用 `LocalRef` 变体类型；mod 入口类不得留在 mixin 配置归属包内。

## 3. 验证

- **conformance 探针**：`probe-mixin` 编译通过；服务端运行 `run.status=pass`，`failureLines=[]`；运行期证据 `[probe-mixin] initialised`、`[probe-mixin] tickServer hook reached 1, nextTickTimeNanos=...` 均出现在日志。
- **内核门禁**：边界 violations=0；pipeline 36 检查 0 失败；patch-rules 35 通过 0 失败；mapping 44 检查 0 失败；platform-forge-family 160 通过 0 失败。
- **G4 差分报告**：11 个注解族 total=11，consistent=11，diff=0，skip=0，failed=0；双引擎 available=true、enabled=true、transformerBound=true；真实目标摘要（Mth 101 方法 / 24 字段 / 2 780 指令；BlockState 3 方法 / 1 字段 / 25 指令）与结构差分写入 `tools/mixin_gate/g4-diff-report.json`，JVM 原始输出留存 `tools/mixin_gate/g4-diff.log`。
- **服务端烟测**：mods-rebase（6 模组 + Boxlib + demo）专用服务端 `Done (1.380s)!`，字面 `ERROR` 计数 0。

## 4. 风险

1. **离线 passthrough 不代表注入正确**：G4 目前只能证明双引擎对真实字节码「无差异透传」，不能证明注入器在真实 mod 目标上匹配/合并正确；该结论依赖游戏内 conformance 与后续真实 mod 集合回归。
2. **self 侧结果镜像上游**：自研适配器尚未持有独立 transformer，差分报告里 self 与上游一致不能作为自研能力达标的证据；矩阵中自研自有能力维持「部分/无」标注。
3. **真实目标选取有限**：本轮仅取两个体量可控的原版类；复杂类（大方法、多分支、合成槽位）上的局部变量捕获、糖参数解析可能暴露离线环境无法复现的边界问题。
4. **既有隔离记录**：`coordinatesdisplay` 专用服务端初始化失败（客户端工具类为 null）在基线已存在，属模组侧/隔离记录，不记为本轮回归；`gate-report.json` 的 bare-bootstrap / Extras 离线 NPE 同为未绑定容器的既有限制。

## 5. 遗留

- 把 conformance 已通过的 `probe-mixin` 配置（及后续真实 mod 配置）接入 G4 链路，产出真实注入下的上游 vs 自研字节码/行为对比，替换当前离线 passthrough 口径。
- 评估自研原生注入器的最小实现边界；在此之前 self 适配器保持反射回退，不进入兼容性关键路径。
- 扩充 G4 真实目标样本（含大方法、接口 mixin、访问器/调用器生成场景），并用结构差分 + 指令计数回归守护。
- 跟进 WS-G 对 conformance 编译/配置发现的调整，确认 mixin 包前缀与入口包不再互相归属（见 `docs/round6/p3-mixin-diff.md` §4）。
