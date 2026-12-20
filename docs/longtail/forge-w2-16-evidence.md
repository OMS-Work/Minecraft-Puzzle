# Forge w2-16 — W2-10/11/12 余项：能量能力、FluidUtil 容器交互、ItemStackHandler NBT 回填、配置同步跨端

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

- Branch: `longtail/forge-w2-16`
- Baseline integration commit: `6b38d8b5f935eb6593e624b19f6fa2128e3c78bb`
- Scope: pick the high-value, offline-verifiable remainder items from the W2-10/11/12 backlog and
  implement concentrated real behavior (not placeholder breadth). Four items landed, exceeding the
  ≥3 requirement. Each carries a selftest/probe assertion that was actually executed in the gate.

## 1. Reference survey (Forge 52.1.21 / 1.21.1)

Reference shapes were inspected against the extracted Forge 52.1.21 classes at
`/e/_puzzle-scratch/w2-4/forge-ref` (`javap -p -s` / `javap -c -p`), cross-checked against the real
`MinecraftForge` 1.21.1 `FluidUtil` source. The 1.20.1 universal jar under `/e/_puzzle-scratch/mcmeta/libraries`
was treated as secondary corroboration only; signatures below follow 1.21.1 / 52.1.21.

- `net.minecraftforge.energy.IEnergyStorage`
  - `int receiveEnergy(int maxReceive, boolean simulate)`
  - `int extractEnergy(int maxExtract, boolean simulate)`
  - `int getEnergyStored()`, `int getMaxEnergyStored()`
  - `boolean canExtract()`, `boolean canReceive()`
- `net.minecraftforge.energy.EnergyStorage`
  - Constructors: `(capacity)`, `(capacity, maxReceive)`, `(capacity, maxExtract)`,
    `(capacity, maxReceive, maxExtract, energy)`. Receipt is capped by free capacity, the per-call
    `maxReceive` allowance and the request; extraction is capped by stored energy, `maxExtract` and the
    request. A non-positive `maxReceive` disables receipt; a non-positive `maxExtract` disables extraction.
  - NBT: stored energy serialized as an `IntTag`; deserialization clamps to `[0, capacity]`.
- `net.minecraftforge.energy.EmptyEnergyStorage`
  - Shared `INSTANCE` singleton; receive/extract return zero, stored/max are zero, neither direction
    enabled.
- `net.minecraftforge.fluids.FluidUtil` (real 1.21.1 source cross-check)
  - `tryFillContainer(ItemStack, IFluidHandler, int, Player, boolean)` /
    `tryEmptyContainer(ItemStack, IFluidHandler, int, Player, boolean)`: simulate first, commit both sides
    only when feasible; result carries the updated container stack.
  - `tryFillContainerAndStow(...)` / `tryEmptyContainerAndStow(...)`: result container is inserted stacked
    into the inventory; only an unaccepted remainder is handed back.
  - `interactWithFluidHandler(Player, InteractionHand, IFluidHandler)`: try fill-from-handler first, then
    empty-into-handler; on success the updated container replaces the held stack.
  - `getFilledBucket(FluidStack)`: water → `WATER_BUCKET`, lava → `LAVA_BUCKET`, empty → `EMPTY`; tagged
    and custom fluids fall back to the generic bucket placeholder in this lane.

## 2. Selected items and before → after

### Item 1 — Energy capability (`IEnergyStorage` / `EnergyStorage` / `EmptyEnergyStorage` / `ForgeCapabilities.ENERGY`)

**Before:** no `IEnergyStorage` type existed in the shim. `ForgeCapabilities` explicitly documented that
the Forge energy storage was not modeled, so `ENERGY` was not declared. The existing
`CapabilityAttachBridge` / `LazyOptional` / `ICapabilityProvider` attachment system had no energy-shaped
provider to resolve.

**After:**

- New `net.minecraftforge.energy.IEnergyStorage` interface with the six reference methods.
- New `net.minecraftforge.energy.EnergyStorage`: four constructors matching the reference; `receiveEnergy`
  accepts `min(freeCapacity, maxReceive, requested)` and `extractEnergy` accepts
  `min(stored, maxExtract, requested)`; simulation does not mutate; `canReceive = maxReceive > 0`,
  `canExtract = maxExtract > 0`; initial energy clamped to `[0, capacity]`; NBT round-trip persists the
  stored energy as an `IntTag` and re-clamps on load.
- New `net.minecraftforge.energy.EmptyEnergyStorage`: `INSTANCE` singleton, zero everywhere, both
  directions disabled.
- `ForgeCapabilities.ENERGY` token registered (`Capability<IEnergyStorage>`, id
  `ForgeCapabilities.ENERGY`); resolves through the same owner-keyed attachment bridge as fluid/item
  handlers.

**Selftest:** extended `PlatformForgeFluidItemHandlerSelfTest` (`verifyEnergyStorage`) — capped receive/
extract against capacity and allowance, passive storage (`maxReceive=0`, `maxExtract=0`) rejects both
directions, empty singleton behavior, NBT energy round-trip, and `ENERGY` token present through the
`CapabilityAttachBridge` with an `EnergyProvider` double.

### Item 2 — `FluidUtil` container ↔ tank transfer subset

**Before:** `tryFillContainer` / `tryEmptyContainer` and the stow variants,
`interactWithFluidHandler(player, hand, handler)`, and `getFilledBucket` were empty/FAILURE placeholders;
the only real transfer was `tryFluidTransfer` between two bare handlers.

**After:**

- `tryFillContainer(container, fluidSource, maxAmount, player, doFill)`: resolves the
  `FLUID_HANDLER_ITEM` capability on the held stack, simulates `source → container`, and commits both
  sides only when feasible; returns the updated container via `itemHandler.getContainer()`.
- `tryEmptyContainer(container, fluidDestination, maxAmount, player, doEmpty)`: same contract with source =
  container, destination = handler.
- `tryFillContainerAndStow` / `tryEmptyContainerAndStow`: after a successful transfer, the produced
  container is inserted stacked into the supplied inventory via `ItemHandlerHelper.insertItemStacked`; a
  fully stowed result keeps the produced container, only an unaccepted remainder is handed back.
- `interactWithFluidHandler(player, hand, handler)`: held stack tried as a fill-from-handler first, then
  as an empty-into-handler; on success the updated stack replaces the held stack.
- `getFilledBucket(fluid)`: water → `WATER_BUCKET`, lava → `LAVA_BUCKET`, empty → `EMPTY`; tagged/custom
  fluids → generic `BUCKET` placeholder.

**Selftest:** extended `PlatformForgeFluidItemHandlerSelfTest` — fill a container from a `FluidTank`,
empty it back into a tank, stow the produced stack into an item handler, verify the remainder semantics
(full stow keeps the produced container; partial stow returns only the remainder), and assert water/lava
bucket mapping. `TestItemFluidHandler` wraps a `FluidTank` behind `IFluidHandlerItem`.

### Item 3 — `ItemStackHandler` standalone NBT serialize / deserialize round-trip

**Before:** deserialization only restored the slot count; a stack left over from a previous fill could
linger in a slot absent from the NBT, and item identity / count / data components were not verified
against a real registry provider.

**After:**

- `serializeNBT(registries)` writes the non-empty slots as a `ListTag` (`Slot` + `Stack` compound),
  matching the reference `Items`/`Slot`/`Stack` layout.
- `deserializeNBT(registries, tag)` first clears every slot so the saved list is the authoritative
  snapshot (slots absent from the NBT come back empty, matching vanilla `ContainerHelper` load), then
  restores each entry with `ItemStack.parseOptional(registries, stackCompound)`.
- The selftest supplies a real provider (`RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)`)
  so vanilla items and components resolve; a damaged stack round-trips its `DataComponents.DAMAGE`
  integer, and a stale pre-fill handler is loaded from the NBT to prove leftover slots are dropped.

**Selftest:** same fluid-item-handler suite — slot count, item identity, count, component round-trip,
stale-slot cleanup, and a components-only NBT往返 are asserted against the real registry provider.

### Item 4 — Config sync over an independent socket endpoint (W2-11 remainder)

**Before:** the config-sync channel only supported the in-JVM loopback queue. There was no side-aware
endpoint to attach a real transport, no SERVER→CLIENT path over an independent socket, and no verifiable
probe for the inbound main-thread deferral semantics.

**After:**

- `ConfigSyncService` gains side-aware endpoints: `endpoint(LogicalSide)`, `attachTransport(transport, side)`,
  `hasTransport(side)`, plus a private `resolveSide()` reading the `puzzle.side` property. The legacy
  loopback `CHANNEL` is retained unchanged; when a transport is attached for the current side,
  `broadcastServerSync` sends on the side endpoint, otherwise it falls back to the loopback queue.
- New probe `PlatformForgeFamilyConfigSocketSelfTest`: a real TCP loopback pair (`ServerSocket(0)`), the
  SERVER and CLIENT config-sync endpoints attached to the two `SocketTransport` ends, a SERVER→CLIENT
  snapshot broadcast. Inbound is routed through a `QueueInboundDispatcher`: the task must stay queued until
  `drain()`, then run on the draining thread (main-thread deferral contract). The probe asserts the
  captured message `origin = "socket"`, `side = CLIENT`, `direction = SERVER_TO_CLIENT`, and that all
  snapshot keys/values survived the socket codec.

**Selftest:** 13 checks in the new socket probe; existing `PlatformForgeFamilyConfigSelfTest` still runs
unchanged (33/0) on the legacy loopback path.

## 3. Changed files

### New forge-shim files

| File | Role |
| --- | --- |
| `forge-shim/src/net/minecraftforge/energy/IEnergyStorage.java` | Energy capability interface (six reference methods). |
| `forge-shim/src/net/minecraftforge/energy/EnergyStorage.java` | Mutable energy storage with receive/extract caps, NBT round-trip. |
| `forge-shim/src/net/minecraftforge/energy/EmptyEnergyStorage.java` | Stateless empty storage singleton. |

### Modified forge-shim files

- `forge-shim/src/net/minecraftforge/common/capabilities/ForgeCapabilities.java`: register the `ENERGY`
  token; drop the prior "energy not modeled" limitation note.
- `forge-shim/src/net/minecraftforge/fluids/FluidUtil.java`: container ↔ tank fill/empty/AndStow subset,
  bare-handler interaction, `getFilledBucket` water/lava mapping; world/block-entity query and placement
  paths stay degraded (see §7).
- `forge-shim/src/net/minecraftforge/items/ItemStackHandler.java`: clear stale slots before NBT restore;
  restore each stack with `ItemStack.parseOptional` against the supplied registry provider.

### Kernel / family (shared) files

- `src/main/java/dev/puzzle/platform/forge/family/config/ConfigSyncService.java`: additive side-aware
  endpoint/transport layer (see §4).

### Tools / selftests

- `tools/kernel_selftest/PlatformForgeFluidItemHandlerSelfTest.java`: extended with energy, container
  action, stow remainder, and NBT/component round-trip assertions (158 checks in gate output).
- `tools/kernel_selftest/PlatformForgeFamilyConfigSocketSelfTest.java`: new TCP-loopback config-sync probe
  (13 checks).
- `tools/kernel_gate.sh`: register the config-socket probe immediately after the existing config
  self-test.
- `conformance/report.json`: refreshed by the 8/8 conformance run on port 27416.

## 4. Shared kernel changes (singled out)

The only shared-family kernel source touched is `ConfigSyncService.java`. The change is strictly additive
and does not alter existing inbound/applicator semantics:

- **Added** `endpoint(LogicalSide)`, `attachTransport(NetworkTransport, LogicalSide)`, `hasTransport(LogicalSide)`,
  private `resolveSide()`, and the `ENDPOINTS` / `TRANSPORTS` maps.
- **Unchanged** the legacy loopback `CHANNEL`, the `encode` / `decode` codec, and the `applyInbound`
  applicator dispatch. The existing `PlatformForgeFamilyConfigSelfTest` still passes 33/0 on the
  loopback-only path.
- **Boundary preserved:** the service still consumes only family network contracts
  (`ChannelService`, `NetworkTransport`, `MessageContext`, `LogicalSide`, `NetworkDirection`); no
  `net.minecraft.*` / `net.minecraftforge.*` platform type appears in the kernel source.

No other `src/main/**` file was modified.

## 5. Self-test / probe integration

- Kernel gate: `tools/kernel_gate.sh` runs the new
  `PlatformForgeFamilyConfigSocketSelfTest` right after the existing config self-test; the extended
  fluid/item-handler suite runs in its existing gate phase.
- Conformance: no new probe contract was required; the existing eight probes (linkage/at/mixin/lifecycle/
  registry/capability/network/resource) still pass against the rebuilt tree.
- Reference doubles live inside the fluid-item-handler suite: `SimpleItemProvider`
  (`FLUID_HANDLER_ITEM`), `EnergyProvider` (`ENERGY`), `TestItemFluidHandler` (`IFluidHandlerItem`
  wrapping a `FluidTank`).

## 6. Gate outputs (this round)

- `./build.sh` → **EXIT 0** (`built build/puzzle.jar`; demo/mod jars rebuilt).
- `./tools/kernel_gate.sh` → **EXIT 0**, **857 checks / 0 failed** (baseline 792; +65 = 13 new
  config-socket checks + 52 fluid/item-handler checks 106→158). Per-suite counts from the gate log:

  | Suite | checks | failed |
  | --- | --- | --- |
  | kernel-pipeline | 36 | 0 |
  | patch-rules | 35 | 0 |
  | kernel-mapping | 44 | 0 |
  | family | 169 | 0 |
  | at-srg | 34 | 0 |
  | registry | 108 | 0 |
  | attachment | 122 | 0 |
  | network | 44 | 0 |
  | payload-channel | 18 | 0 |
  | config (loopback) | 33 | 0 |
  | config-socket (new) | 13 | 0 |
  | reload-listeners | 4 | 0 |
  | fluid-item-handler | 158 | 0 |
  | eventbus-semantics | 28 | 0 |
  | client-only-guard | 11 | 0 |

- Conformance (port **27416**): `build` → `run --port 27416` → `verify` → `report`; run status `pass`,
  **8/8** probe contracts pass: `probe-linkage`, `probe-at`, `probe-mixin`, `probe-lifecycle`,
  `probe-registry`, `probe-capability`, `probe-network`, `probe-resource`. Refreshed
  `conformance/report.json` is committed.
- `./pdt issues --fail-on P0` → **EXIT 0**; counts `P0=0 P1=0 P2=0`.
- `./pdt audit` → **EXIT 0**; `problems: 0` (1161 java files scanned; unused-import heuristic 80, none
  escalated).

## 7. Residual gaps and honest limitations

- **World / block-entity fluid lookup not wired:** `getFluidHandler(Level, BlockPos, Direction)`,
  `tryPickUpFluid`, `tryPlaceFluid`, and `destroyBlockOnFluidPlacement` remain degraded; the world query
  lane is not connected in this project.
- **Player inventory capability lookup and overflow stowage not modeled:** the real
  `interactWithFluidHandler` resolves the player's `ITEM_HANDLER` capability and routes through the stow
  variants; creative-mode container preservation, full-stack split handling, and `giveItemToPlayer`
  overflow are not implemented. The shim stow inserts a single produced stack and returns the remainder.
- **Sound playback not modeled:** bucket-fill / bucket-empty sound actions are no-ops in this lane.
- **`getFilledBucket` scope:** only water and lava resolve to filled buckets; tagged fluids and custom
  fluids fall back to the generic `BUCKET` placeholder rather than carrying their fluid tag.
- **Simulation side-bookkeeping not modeled:** the reference fills/drains a scratch copy's handler during
  simulation so `getContainer()` recomputes the held stack; the shim has no per-stack capability copy, so
  on simulation neither side mutates and the held stack is returned as-is. This is documented in
  `FluidUtil` javadoc.
- **Config sync not on real MC Netty:** the cross-end evidence is a family `SocketTransport` over an
  independent-process TCP loopback; real Minecraft client/server Netty channel bridging and per-player
  recipient routing are not implemented. The dispatcher in the probe is a self-test queue; on a real
  connection the shim-layer main-thread dispatcher replaces it.
- **Energy capability persistence/network not bridged:** `EnergyStorage` NBT round-trip works standalone;
  world save/load integration, network sync of energy levels, and third-party energy-unit bridges are out
  of scope this round.
