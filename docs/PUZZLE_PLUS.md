# Puzzle+

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Puzzle+ is the cross-version component of Minecraft Puzzle. It translates mods built for an older Minecraft
release to the release Minecraft Puzzle runs, **without touching the mod file** — the translation happens in
memory / in Minecraft Puzzle's cache, and the original jar stays byte-identical.

```
dist/Puzzle-0.1.0.zip
├── puzzle.jar          core loader + shims
├── plus-shim.jar       cross-version API shims (loaded only when a mod was translated)
└── ...
```

## What it does

1. **Symbol translation.** For every mod whose `fabric.mod.json` / `neoforge.mods.toml` declares an
   older `minecraft` dependency, Puzzle+ downloads that release's intermediary and Mojang mappings,
   composes a `plus-<source>-to-<target>.tiny`, and remaps the mod's classes into the running
   release's names. The tiny file is cached per game directory in `.puzzle/mappings/plus/`.
2. **Mixin repair.** Mixin configs and annotation targets are rewritten after remapping: leftover
   intermediary member names (`method_1234`) and mismatched descriptors are resolved against the
   composition table, and `@Inject` handlers targeting non-void methods get
   `CallbackInfoReturnable` instead of `CallbackInfo`.
3. **API shims.** 1.20.1 Fabric API surfaces that changed or disappeared (`FabricLauncherBase`,
   `PlayerBlockBreakEvents`, `ResourceManagerHelper`, …) live in `plus-shim.jar`, and are only put on
   the class path when at least one mod went through translation.

## Toggles and diagnostics

| Property | Effect |
| --- | --- |
| `-Dpuzzle.plus=false` | disable translation entirely |
| `-Dpuzzle.debug.events=true` | print event dispatch, subscriber, model layer and merge diagnostics |

Log lines:

```
[Puzzle+] cross-version table plus-1.20.1-to-1.21.1.tiny: 61706 member(s), 4944 unmapped
[Puzzle+] composed cross-version mappings 1.20.1 -> 1.21.1 in 15496 ms
[Puzzle+] translated ssc.jar (1.20.1 -> 1.21.1)
[Puzzle+] fixed mixin targets in 42 class(es) of ssc.jar
[Puzzle+] cross-version API shims loaded
```

## Limits (honest list)

* Members removed from the target release (`SharedConstants.DEBUG_*`, parts of the 1.20 criterion
  API) cannot be remapped. Mods that touch them need a shim class or a small compatibility patch.
* Data formats changed in 1.21 (data components, registry codecs). Items and blocks usually survive
  translation; custom NBT payloads and removed registries may not.
* Mixin injections whose target moved to a superclass are repaired by name/descriptor, not by
  hierarchy analysis; a handful of advanced mixins still need manual treatment.

## Verification

`python3 tools/reference_check.py` covers the loader itself. Cross-version smoke test used during
development:

```
./puzzle --target client --game-dir /tmp/plus --mods /tmp/plusmods --accept-eula \
    -- --quickPlaySingleplayer quickworld
```

## Shape Shifter Curse 1.20.1 smoke test (2026-11-28)

Status: the server boots far enough to generate terrain, but it is **not playable yet**.

What works after translation:

* `ssc.jar`, `apoli` and the nested `calio` jar are translated (`class_` references are gone).
* 1.20.1 `AbstractCriterionTriggerInstance` (deleted in 1.21) is provided by `plus-shim` and mapped
  through the cross-version table instead of being dropped.
* Nested JiJ libraries now get their own translation pass (`PuzzlePlus.translateNested`), including
  range declarations such as `>=1.20` that fall back to `1.20.1`.

Open blockers (all 1.20.1 API surface):

1. `CriteriaTriggers.register(CriterionTrigger)` — provided as a compat method, but `@Invoker`
   mixins (`calio.mixins.json:CriteriaRegistryInvoker`) are resolved by Mixin before the compat
   method is visible, so the invoker still fails during target transformation.
2. `net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking$PlayChannelHandler` — apoli uses the
   1.20.1 channel callback API; 1.21 Fabric is payload based. This needs a legacy channel bridge.
3. `BuiltInRegistries.field_41176` and other members missing from the generated table; these need a
   fallback strategy (same-name lookup, then structural match).
4. Mixin `@Shadow` members that moved to a superclass are still reported as "not located".

Until (1)-(4) are addressed, treat Puzzle+ as an experimental path: it does not change the 1.21.1
matrix (358 mods, both sides 0 failures) and is only activated for jars declaring an older
`minecraft` dependency.

## 1.20.1 → 1.21.1 实测状态（2026-12-13）

- **能够自动识别**：无 `minecraft` 依赖的旧模组（如 AppleSkin 2.5.x）通过“旧 fabricloader 下限 + 已删除类引用”判定为 1.20.1；区间声明只在最低版本为 1.20/1.20.1 时翻译。
- **映射合成**：以 named 名为锚点，并处理跨版本换包（`ClientboundCustomPayloadPacket` 从 `protocol.game` 移到 `protocol.common`）；1.20.1→1.21.1 共 69,659 行。
- **被删 API 重写**：`LegacyPacketFix` 把 1.20.1 的 `(ResourceLocation, FriendlyByteBuf)` 自定义包构造器改写为 `LegacyPackets.clientbound/serverbound(...)`（`plus-shim`），已实测命中 AppleSkin `SyncHandler`。
- **缓存完整性**：翻译缓存只有包含非空 `.class` 才算可用；半截缓存自动重建。
- **已验证**：AppleSkin 1.20.1 + Fabric API + cloth-config 客户端翻译后到标题界面不崩；进入世界的玩家 tick 验证受本机资源加载速度限制，仍待跑通。
