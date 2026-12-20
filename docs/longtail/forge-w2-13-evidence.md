# Forge w2-13 — JEI next blocker: `ChannelBuilder.payloadChannel()` / `PayloadConnection`

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

- Branch: `longtail/forge-w2-13`
- Baseline integration commit: `267f5cc14e2ca0553482572ed33c448705a93382`
- Scope: implement the Forge 1.21.1 modern payload channel shape against the existing
  `CustomPayloadEvent.Context` / `ForgePayloadBridge` / `ChannelService` family, and re-run the
  real JEI sample to drive the next blocker. No shared-family kernel source was changed (see
  “Shared kernel changes”).

## 1. Reference survey (Forge 52.1.21, 1.21.1)

Reference classes were inspected with `javap -p -s` against the extracted Forge 52.1.21 jar at
`E:\_puzzle-scratch\w2-4\forge-ref`. Signatures mirrored this round:

- `net.minecraftforge.network.ChannelBuilder`
  - `payloadChannel()` → `PayloadConnection<CustomPacketPayload>`
- `net.minecraftforge.network.payload.PayloadConnection<BASE extends CustomPacketPayload>`
  - `<BUF, NEWBASE> PayloadProtocol<BUF, NEWBASE> protocol(NetworkProtocol<BUF>)`
  - convenience: `configuration()` / `login()` / `play()` / `any()` and their `Consumer` variants.
- `net.minecraftforge.network.simple.BaseProtocol<FLOW, PROTOCOL extends BaseProtocol<FLOW, PROTOCOL>>`
  - `FLOW flow(PacketFlow)`, `clientbound()`, `serverbound()`, `bidirectional()` (erased to
    `Object` in the bytecode signature, matching the reference).
- `net.minecraftforge.network.payload.PayloadProtocol<BUF, BASE>`
  - extends `BaseProtocol<PayloadFlow<BUF, BASE>, PayloadProtocol<BUF, BASE>>` and `PayloadConnection<BASE>`.
- `net.minecraftforge.network.payload.PayloadFlow<BUF, BASE>`
  - `<MSG extends BASE> PayloadFlow<BUF, BASE> add(Type<MSG>, StreamCodec<BUF, MSG>, BiConsumer<MSG, Context>)`
  - `addMain(...)` marker; `Channel<CustomPacketPayload> build()`.
- `net.minecraftforge.network.NetworkProtocol<BUF>`: `PLAY` (`RegistryFriendlyByteBuf`), `LOGIN`,
  `CONFIGURATION` (`FriendlyByteBuf`).
- `net.minecraftforge.network.NetworkDirection`: real Forge constants `PLAY_TO_CLIENT`,
  `PLAY_TO_SERVER`, plus login/configuration aliases; `buildPacket(Channel<MSG>, MSG)` wraps the
  payload in the matching vanilla custom-payload packet.

The JEI construction chain (verified from bytecode of `mezz.jei.forge.network.NetworkHandler`):

```
ChannelBuilder.named(rl)
  .networkProtocolVersion(1)
  .optional()
  .payloadChannel()
  .play()
  .serverbound()
  .add(...)            // 8 server-bound payloads
  .clientbound()
  .add(...)            // 2 client-bound payloads
  .build()
```

## 2. Implemented classes

### New forge-shim files

| File | Role |
| --- | --- |
| `forge-shim/src/net/minecraftforge/network/NetworkProtocol.java` | Stage enum (`PLAY`/`LOGIN`/`CONFIGURATION`) over the vanilla `ConnectionProtocol`. |
| `forge-shim/src/net/minecraftforge/network/payload/PayloadConnection.java` | Public payload-connection interface: stage entry points and `Consumer` variants. |
| `forge-shim/src/net/minecraftforge/network/payload/PayloadProtocol.java` | Public protocol interface bound to `PayloadFlow`; inherits the direction flows from `BaseProtocol`. |
| `forge-shim/src/net/minecraftforge/network/payload/PayloadFlow.java` | Public flow interface: `add` / `addMain` / `build`. |
| `forge-shim/src/net/minecraftforge/network/payload/PayloadEntry.java` | Record holding payload `Type`, stream codec, handler and `PacketFlow`; encode/dispatch helpers. |
| `forge-shim/src/net/minecraftforge/network/simple/BaseProtocol.java` | Generic `FLOW`/`PROTOCOL` base mirroring the reference; direction methods erase to `Object` in bytecode. |
| `forge-shim/src/net/minecraftforge/network/PayloadConnectionImpl.java` | Concrete connection; accumulates entries and materializes the channel on `build()`. |
| `forge-shim/src/net/minecraftforge/network/PayloadProtocolImpl.java` | Concrete protocol; opens flows per direction and delegates stage switches back to the connection. |
| `forge-shim/src/net/minecraftforge/network/PayloadFlowImpl.java` | Concrete flow; registers entries and returns the channel from `build()`. |
| `forge-shim/src/net/minecraftforge/network/PayloadChannelShim.java` | Concrete `Channel<CustomPacketPayload>`; type-id → entry registry, inbound dispatch with a `Context`, encode via the registered codec. Static registry keyed by payload type id feeds the real-connection bridge. |

### Modified forge-shim files

- `ChannelBuilder.java`: added `payloadChannel()` returning the `PayloadConnectionImpl` bound to the
  builder’s name / protocol version / optional flag / version tests.
- `Channel.java`: reshaped to the reference channel shape — `getName()`, `getProtocolVersion()`,
  `isRemotePresent(Connection)`, abstract `encode(FriendlyByteBuf, MSG)`, `send(MSG, Connection)`,
  `reply(MSG, Context)`; `VersionTest` retained.
- `ForgePayloadBridge.java`: inbound dispatch first resolves the owning `PayloadChannelShim` by
  payload type id, builds a `CustomPayloadEvent.Context` from the captured peer, and dispatches; the
  legacy integer-id `ChannelService` path remains as fallback.
- `NetworkDirection.java`: added the real Forge direction constants as aliases and
  `buildPacket(Channel, MSG)` wrapping the payload into `ClientboundCustomPayloadPacket` /
  `ServerboundCustomPayloadPacket`.

### Wiring notes

- The payload channel keeps its own type-id → handler map inside the shim, mirroring the existing
  NeoForge `NeoForgePayloads` pattern. The family-neutral `ChannelService` still carries the legacy
  integer-id `SimpleChannel` traffic; no Forge/vanilla payload type leaked into the family kernel.
- Inbound: platform codec decodes the payload, the bridge locates the channel by
  `payload.type().id()`, and the registered handler receives the decoded payload plus a
  `CustomPayloadEvent.Context` (connection / sender / side captured by the inbound peer).
- Outbound: `Channel.send` / `reply` and `NetworkDirection.buildPacket` wrap the payload in a
  vanilla custom-payload packet. Real-connection send over the platform transport is not exercised
  by this round’s offline server runs.

## 3. Kernel self-test

New test: `tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java` (18 checks, 0 failed).

Coverage:

- `payloadChannel()` returns a non-null connection; `configuration()` / `login()` / `play()` /
  `any()` each open a non-null protocol.
- `serverbound()` returns a flow; `add()` returns the same flow for chaining; `build()` returns a
  channel preserving the channel name and protocol version.
- The public bridge dispatches the registered payload to its handler exactly once; payload content
  survives; a `Context` is attached and defaults to unhandled; `handle()` arrives client-side.
- `PLAY_TO_CLIENT` wraps a `ClientboundCustomPayloadPacket`; `PLAY_TO_SERVER` wraps a
  `ServerboundCustomPayloadPacket`.

Registered in `tools/kernel_gate.sh` after the existing network self-test.

## 4. Gate results (worktree `forge-w2-13`)

| Gate | Command | Result |
| --- | --- | --- |
| Build | `./build.sh` | **EXIT 0** (`built build/puzzle.jar`; demo/loader mods packaged) |
| Kernel gate | `./tools/kernel_gate.sh` | **EXIT 0**, 753 checks, 0 failed |
| Conformance build | `python tools/conformance.py build` | EXIT 0; compiled=8 skipped=0 |
| Conformance run | `python tools/conformance.py run --timeout 180 --port 27413` | EXIT 0; server reached `Done` |
| Conformance verify | `python tools/conformance.py verify` | **8/8 PASS**, fail=0, skip=0 |
| PDT issues | `./pdt issues --fail-on P0` | **EXIT 0**; P0=0 P1=0 P2=0, no issues matched |
| PDT audit | `./pdt audit` | **EXIT 0**; problems=0 (86 tools, 1157 java files, 220 compat classes) |

Kernel gate per-item (all 0 failed):

| Self-test | Checks |
| --- | --- |
| kernel-pipeline | 36 |
| patch-rules | 35 |
| kernel-mapping | 44 |
| platform-forge-family | 169 |
| platform-forge-family-at-srg | 34 |
| platform-forge-family-registry | 108 |
| platform-forge-family-attachment | 122 |
| platform-forge-family-network | 44 |
| platform-forge-family-payload-channel | 18 |
| platform-forge-family-config | 33 |
| platform-forge-reload-listeners | 4 |
| platform-forge-fluid-item-handler | 106 |

`conformance/report.json` was refreshed by the conformance run/verify and committed with this round.

## 5. JEI before → after

Sample jar (read-only):
`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\jei-1.21.1-forge-19.76.1.484.jar`

### Before (baseline w2-4)

Log: `E:\Minecraft-Puzzle-wt\forge-w2-4\conformance\build\tier-b-run-forge-w24b\jei-1.21.1-forge-19.76.1.484\server.log`

```
[Puzzle] mod jei failed in mezz.jei.forge.JustEnoughItems: java.lang.reflect.InvocationTargetException
Caused by: java.lang.NoSuchMethodError: 'net.minecraftforge.network.payload.PayloadConnection
    net.minecraftforge.network.ChannelBuilder.payloadChannel()'
```

### Intermediate (this round, before the `BaseProtocol` erasure fix)

After adding `payloadChannel()`, the next blocker surfaced at the direction flow:

```
Caused by: java.lang.NoSuchMethodError: 'java.lang.Object
    net.minecraftforge.network.payload.PayloadProtocol.serverbound()'
```

Root cause: upstream declares `serverbound()` on a generic `BaseProtocol<FLOW, ...>` type variable,
so the bytecode return descriptor erases to `Object`. Declaring it on the concrete protocol with a
`PayloadFlow` return produced a different descriptor. Splitting the generic `BaseProtocol` restores
the reference erasure.

### After (this round, final)

Log: `E:\Minecraft-Puzzle-wt\forge-w2-13\conformance\build\tier-b-run-forge-w213\jei-1.21.1-forge-19.76.1.484\server.log`

- Mod constructed through the full `payloadChannel().play().serverbound().add(...).clientbound().add(...).build()` chain.
- `[Puzzle] initialised jei`; no `NoSuchMethodError` / `NoClassDefFoundError` / `LinkageError` / exception in the log.
- Server reached `Done (4.961s)! For help, type "help"`.
- Runner result: `discovered=True constructed=True world=True`; status success (the process exit code
  reported by the harness is 1 because the runner kills the server tree after the `Done` marker; the
  mod itself did not fail).

### Optional non-regression: enchdesc

Log: `E:\Minecraft-Puzzle-wt\forge-w2-13\conformance\build\tier-b-run-forge-w213\enchdesc-forge-1.21.1-21.1.11\server.log`

- `enchdesc-forge-1.21.1-21.1.11` constructed and reached `Done (5.115s)!`; no mod-failure or
  exception line in the log. No regression observed from the payload-channel changes.

## 6. Residual gaps and honest limitations

1. **Handler-protocol overloads not implemented**: upstream `protocol(AttributeKey<CTX>, NetworkProtocol)`
   and the `SimplePacket<CTX>` handler flow are not part of this round. Only the plain
   `StreamCodec` payload path is wired.
2. **Main-thread vs network-thread dispatch**: `addMain` is kept as a shape marker; the shim does not
   yet distinguish main-thread and network-thread handlers. All entries currently route through the
   attached inbound dispatcher.
3. **Channel-list handshake exchange**: `isRemotePresent(Connection)` only checks that a live
   connection exists; the real `NetworkInstance` remote-channel-list comparison is not wired yet.
   `VersionTest` predicates are retained for shape parity but do not yet participate in login negotiation.
4. **Real outbound transport**: packet wrapping via `Channel.send` / `reply` / `buildPacket` is in
   place, but round-trip over the platform socket/connection transport was not exercised by offline
   server runs; family socket transport is covered separately by the existing network self-test.
5. **Stage-specific packet building**: `NetworkProtocol.buildPacket(PacketFlow, Channel, MSG)` is not
   implemented; outbound packets are built from the connection/arrival direction instead.
6. **Legacy simple-channel bridge**: the existing integer-id `ChannelService` fallback is unchanged;
   this round only adds the payload-channel lookup ahead of it.
7. **Tier B real-mod matrix**: the conformance verify gate counts Tier A probes only; Tier B entries
   in `report.json` are recorded as skip/other and were not booted by this round’s harness.

## 7. Shared kernel changes

None. No file under `src/main/java/dev/puzzle/compat/**` or the family kernel
(`dev.puzzle.platform.forge.family.**`) was modified. All additions live in the forge-shim layer, the
new standalone selftest, the gate script, and the refreshed conformance report.

## 8. Verification commands

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META=/e/_puzzle-scratch/mcmeta
export PUZZLE_VERSION_JSON=/e/_puzzle-scratch/mcmeta/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json
export GOROOT=/e/_puzzle-scratch/go/go
export PATH=$GOROOT/bin:/e/Minecraft-Puzzle-wt/pywrap:$PATH
unset _JAVA_OPTIONS

./build.sh
./tools/kernel_gate.sh
python tools/conformance.py build
python tools/conformance.py run --timeout 180 --port 27413
python tools/conformance.py verify
./pdt issues --fail-on P0
./pdt audit
```

Standalone JEI rerun (scratch script, not committed):
`E:\_puzzle-scratch\w2-13\tier_b_run_forge_w213.py` (port 27813+, isolated game dir under
`conformance/build/tier-b-run-forge-w213`).
