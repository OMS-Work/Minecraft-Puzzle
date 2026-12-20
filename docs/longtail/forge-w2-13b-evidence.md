# Forge w2-13b — W2-13 余项收口：handler 协议重载 / 主线程派发 / buildPacket / 握手协商 / TCP 往返

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

- Branch: `longtail/forge-w2-13b`
- Baseline integration commit: `6b38d8b5f935eb6593e624b19f6fa2128e3c78bb`
- Worktree: `E:\Minecraft-Puzzle-wt\forge-w2-13b`
- Scope: close out the six residual items listed in
  `docs/longtail/forge-w2-13-evidence.md` §6. This round adds the handler-protocol
  overload (`protocol(AttributeKey<CTX>, NetworkProtocol)`) and the `SimplePacket<CTX>`
  flow, distinguishes main-thread from network-thread dispatch, implements
  `NetworkProtocol.buildPacket`, wires a minimal channel-list handshake with real
  `VersionTest` participation, and proves a client↔server TCP round-trip over the neutral
  socket transport. No shared-family kernel source was changed (see “Shared kernel changes”).

## 1. Reference survey (Forge 52.1.21, 1.21.1)

Reference classes were re-inspected with `javap -p -s` against the extracted Forge 52.1.21
jar at `E:\_puzzle-scratch\w2-4\forge-ref` (`D:\forge\runtime\jdk-21.0.9+10\bin\javap.exe`).
Signatures mirrored this round:

- `net.minecraftforge.network.NetworkProtocol<BUF>`: `PLAY` (`RegistryFriendlyByteBuf`),
  `LOGIN`, `CONFIGURATION` (`FriendlyByteBuf`); `buildPacket(PacketFlow, Channel<MSG>, MSG)`
  is an **instance method** and wraps the payload in the matching vanilla custom-payload
  packet (`CLIENTBOUND` → `ClientboundCustomPayloadPacket`, `SERVERBOUND` →
  `ServerboundCustomPayloadPacket`). A second overload taking a payload `ResourceLocation`
  and a `Consumer<BUF>` buffer writer exists upstream for shape parity.
- `net.minecraftforge.network.payload.handler.PayloadHandlerProtocol` extends
  `BaseProtocol<PayloadHandlerFlow<BUF, BASE>, PayloadHandlerProtocol<BUF, BASE>>` and
  remains a `PayloadConnection<BASE>`.
- `net.minecraftforge.network.payload.handler.PayloadHandlerFlow` registers a handler packet
  type with a `Type<MSG>` + `StreamCodec<BUF, MSG>`; the inbound payload must implement
  `net.minecraftforge.network.simple.handler.SimplePacket<CTX>`, whose
  `boolean handle(CTX, CustomPayloadEvent.Context)` is invoked on dispatch.
- `net.minecraftforge.network.simple.handler.SimplePacket<C>`:
  `boolean handle(C context, CustomPayloadEvent.Context event)`.

## 2. Implemented classes

### New forge-shim files

| File | Role |
| --- | --- |
| `forge-shim/src/net/minecraftforge/network/simple/handler/SimplePacket.java` | `SimplePacket<C>` interface; handler-protocol payload shape; `handle(C, Context)`. |
| `forge-shim/src/net/minecraftforge/network/payload/handler/PayloadHandlerProtocol.java` | Handler protocol stage interface; inherits `BaseProtocol` direction flows, stays a `PayloadConnection`. |
| `forge-shim/src/net/minecraftforge/network/payload/handler/PayloadHandlerFlow.java` | Handler flow interface: `add(Type, StreamCodec)`, `addMain(Type, StreamCodec)`, `add(Type, StreamCodec, BiConsumer)`, `build()`. |
| `forge-shim/src/net/minecraftforge/network/PayloadHandlerProtocolImpl.java` | Concrete handler protocol; opens a handler flow per direction; stage switches delegate back to the connection. |
| `forge-shim/src/net/minecraftforge/network/PayloadHandlerFlowImpl.java` | Concrete handler flow; accumulates entries on the owning `PayloadConnectionImpl`; `build()` materializes the channel. |
| `forge-shim/src/net/minecraftforge/network/PayloadChannelTestHooks.java` | Selftest-only accessors exposing the package-private shim internals (dispatcher override, main-thread marker, remote negotiation, entry lookup). Not part of the mod-facing contract. |

### Modified forge-shim files

- `payload/PayloadConnection.java`: added the
  `protocol(AttributeKey<CTX>, NetworkProtocol<BUF>)` overload plus its `Consumer` variant
  and `configuration/login/play/any(AttributeKey)` convenience overloads; `setAttribute`
  default no-op for offline/selftest context binding.
- `payload/PayloadEntry.java`: record expanded from 4 to 7 components — `type`, `codec`,
  `consumer`, `flow`, `mainThread`, `contextKey`, `attributeFallback`. `dispatch` resolves
  the handler context from the channel attribute first, then the connection attribute map,
  and invokes `SimplePacket.handle(CTX, Context)` on the handler path; otherwise falls back
  to the explicit `BiConsumer`.
- `payload/PayloadFlow.java` / `PayloadFlowImpl.java`: `addMain` now records the main-thread
  flag instead of being a bare shape marker.
- `PayloadConnectionImpl.java`: handler-protocol registration (`addHandler`); when no explicit
  consumer is supplied, the entry wraps the `SimplePacket.handle` callback; context resolves
  `context.attr(key)` → connection attributes map; `build()` binds every accumulated entry to
  the channel once.
- `PayloadProtocolImpl.java`: handler-protocol stage switch delegating back to the connection.
- `PayloadChannelShim.java`:
  - **Dispatch**: `addMain` entries are queued through the attached `InboundDispatcher`
    (default `RealConnectionDispatcher.INSTANCE`); plain `add` entries run inline on the
    inbound thread. A static `testDispatcher` hook lets selftests stand in for the main-thread
    scheduler.
  - **Handshake**: static `REMOTE_PRESENT` map records each connection's remote-advertised
    channel id → protocol version; `recordRemote` / `isRemotePresent` consult it;
    `acceptsRemote(NetworkDirection, Connection, int)` selects the channel's client/server
    `VersionTest` by arrival direction and evaluates it against `PRESENT` / `MISSING` plus
    the advertised version.
  - `ByType` registry feeds the real-connection bridge lookup.
- `NetworkProtocol.java`: two `buildPacket` overloads — `(PacketFlow, Channel<MSG>, MSG)`
  wraps a `CustomPacketPayload` by direction; `(PacketFlow, ResourceLocation, Consumer<B>)`
  assembles bytes into an internal `RawPayload` and wraps it (honest limitation: the receive
  side needs a separately registered codec; see §5).
- `ForgePayloadBridge.java`: the three inbound paths (server connection, client connection,
  generic dispatch) record the remote announcement from `HandshakePayload` before
  `ChannelHandshake` validation; modern payload channel resolution by type id precedes the
  legacy integer-id `ChannelService` fallback.

### Wiring notes

- The payload channel keeps its own type-id → handler map inside the shim, mirroring the
  existing NeoForge `NeoForgePayloads` pattern. The family-neutral `ChannelService` still
  carries the legacy integer-id `SimpleChannel` traffic; no Forge/vanilla payload type leaked
  into the family kernel.
- Inbound: platform codec decodes the payload, the bridge locates the channel by
  `payload.type().id()`, builds a `CustomPayloadEvent.Context` from the captured peer, and
  the registered handler receives the decoded payload plus context. Handler-path entries
  resolve the bound `CTX` and call `SimplePacket.handle`.
- Outbound: `Channel.send` / `reply` and `NetworkProtocol.buildPacket` wrap the payload in a
  vanilla custom-payload packet. Real MC Netty transport is not exercised this round; the TCP
  round-trip proof runs over the family-neutral `SocketTransport` (see §5 residual).

## 3. Kernel self-test

Existing test: `tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java`
(registered at `tools/kernel_gate.sh:115`; no gate-script edit was needed this round).

This round's assertions, grouped A–I (**41 passed, 0 failed**):

- **A. payloadChannel() + stage shape** — connection non-null; `configuration()` / `login()` /
  `play()` / `any()` each open a non-null protocol.
- **B. flow registration + build()** — `serverbound()` flow; `add()` returns the same flow for
  chaining; `build()` preserves channel name and protocol version.
- **C. bridge dispatch with context** — registered payload dispatched exactly once; payload
  content survives; `Context` attached, defaults to unhandled; handler arrives client-side.
- **D. Forge direction constants** — `PLAY_TO_CLIENT` wraps a `ClientboundCustomPayloadPacket`;
  `PLAY_TO_SERVER` wraps a `ServerboundCustomPayloadPacket`.
- **E. handler protocol: `AttributeKey<CTX>` + `SimplePacket<CTX>`** —
  `protocol(AttributeKey, NetworkProtocol)` opens a `PayloadHandlerProtocol`; `serverbound()`
  returns a flow; `build()` preserves the handler channel name; bridge dispatches the
  `SimplePacket`; `handle` invoked exactly once; connection-bound context reaches `handle()`;
  packet content survives.
- **F. addMain vs network-thread dispatch** — an `addMain` entry is deferred to the
  main-thread queue (not yet run inline); a plain `add` entry runs inline on the inbound
  thread; after the queue drains the main-thread handler runs once; `addMain` marker recorded
  for the main entry and not for the plain entry.
- **G. `NetworkProtocol.buildPacket` by direction** — `CLIENTBOUND` wraps a
  `ClientboundCustomPayloadPacket`; `SERVERBOUND` wraps a `ServerboundCustomPayloadPacket`.
- **H. channel-list handshake + `VersionTest` negotiation** — after a listed handshake the
  channel is remote-present; an exact version match is accepted by its `VersionTest`; an exact
  version mismatch is rejected; an unlisted optional channel is not remote-present but its
  `ACCEPT_MISSING` test accepts the missing state.
- **I. real TCP socket transport** — neutral `SocketTransport` loopback: client → server ping
  received with matching sequence/text; server → client pong reply received with matching
  sequence/text.

## 4. Gate results (worktree `forge-w2-13b`)

| Gate | Command | Result |
| --- | --- | --- |
| Build | `./build.sh` | **EXIT 0** (`built build/puzzle.jar`; demo/loader mods packaged) |
| Kernel gate | `./tools/kernel_gate.sh` | **EXIT 0**, 815 checks, 0 failed |
| Conformance build | `python tools/conformance.py build` | EXIT 0; compiled=8 skipped=0 |
| Conformance run | `python tools/conformance.py run --timeout 180 --port 27414` | EXIT 0; server reached `Done`; run status `pass`, 23.2 s |
| Conformance verify | `python tools/conformance.py verify` | **8/8 PASS**, fail=0, skip=0, total=8 |
| PDT issues | `./pdt issues --fail-on P0` | **EXIT 0**; P0=0 P1=0 P2=0, no issues matched |
| PDT audit | `./pdt audit` | **EXIT 0**; problems=0 (86 tools, 1164 java files, 220 compat classes) |

Kernel gate per-item (all 0 failed), from `E:\_puzzle-scratch\w2-13b\gate.log`:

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
| platform-forge-family-payload-channel | 41 |
| platform-forge-family-config | 33 |
| platform-forge-reload-listeners | 4 |
| platform-forge-fluid-item-handler | 106 |
| platform-forge-eventbus-semantics | 28 |
| client-only-guard | 11 |

`conformance/report.json` was refreshed by the conformance run/verify and committed with this
round.

## 5. Residual items: before → after

### 5.1 Handler-protocol overloads (`AttributeKey<CTX>`, `SimplePacket<CTX>`)

- **Before (w2-13)**: only the plain `StreamCodec` payload path was wired. Upstream
  `protocol(AttributeKey<CTX>, NetworkProtocol)` and the `SimplePacket<CTX>` handler flow did
  not exist in the shim; no handler protocol stage could be opened.
- **After (w2-13b)**: `PayloadConnection.protocol(AttributeKey<CTX>, NetworkProtocol)` returns a
  `PayloadHandlerProtocol`; `PayloadHandlerFlow` registers `Type<MSG>` + `StreamCodec`; the
  inbound payload implements `SimplePacket<CTX>` and its `handle(CTX, Context)` is invoked on
  dispatch, with the connection-bound context resolved from the channel attribute then the
  connection attribute map. Verified by selftest group E (5 assertions).

### 5.2 `addMain` main-thread vs network-thread dispatch

- **Before**: `addMain` was kept as a shape marker; the shim did not distinguish main-thread and
  network-thread handlers. All entries routed through the attached inbound dispatcher.
- **After**: `PayloadEntry.mainThread` records whether the entry was registered through
  `addMain`. `PayloadChannelShim.dispatch` queues main-thread entries through the attached
  `InboundDispatcher` (default `RealConnectionDispatcher.INSTANCE`; selftest swaps in a
  `QueueInboundDispatcher`); plain `add` entries run inline on the inbound thread. Verified by
  selftest group F (6 assertions): deferred main entry, inline plain entry, post-drain main entry,
  and marker parity.

### 5.3 Channel-list handshake exchange and `VersionTest` negotiation

- **Before**: `isRemotePresent(Connection)` only checked that a live connection existed; the
  real remote-channel-list comparison was not wired. `VersionTest` predicates were retained for
  shape parity but did not participate in login negotiation.
- **After**: `PayloadChannelShim.REMOTE_PRESENT` records each connection's remote-advertised
  channel id → version; `ForgePayloadBridge` records announcements on all three inbound paths
  before validation; `isRemotePresent` consults the recorded list (non-null connection fallback
  preserved for connections without a recorded list yet); `acceptsRemote` selects the channel's
  client/server `VersionTest` by arrival direction and evaluates it against `PRESENT` /
  `MISSING` plus the advertised version. Verified by selftest group H (6 assertions): present +
  exact match accepted, present + mismatch rejected, missing optional accepted.

### 5.4 Real outbound transport / connection round-trip

- **Before**: packet wrapping via `Channel.send` / `reply` / `buildPacket` was in place, but
  round-trip over the platform socket/connection transport was not exercised by offline server
  runs.
- **After**: a loopback TCP round-trip over the family-neutral `SocketTransport` is covered by
  selftest group I: client → server ping (sequence/text match) and server → client pong reply
  (sequence/text match) over a real local socket.
- **Residual**: this TCP path runs through the neutral family socket service, **not** the real
  MC Netty custom-payload pipeline. Real Netty connection attach, handshake channel-list
  exchange over the wire, and receive-side codec dispatch of Forge payloads remain a later round.

### 5.5 `NetworkProtocol.buildPacket`

- **Before**: `NetworkProtocol.buildPacket(PacketFlow, Channel, MSG)` was not implemented;
  outbound packets were built from the connection/arrival direction instead.
- **After**: two overloads implemented — `(PacketFlow, Channel<MSG>, MSG)` wraps a
  `CustomPacketPayload` into `ClientboundCustomPayloadPacket` / `ServerboundCustomPayloadPacket`
  by flow; `(PacketFlow, ResourceLocation, Consumer<B>)` assembles bytes into an internal
  `RawPayload` for shape parity. Verified by selftest group G (2 assertions).
- **Residual**: the second overload's `RawPayload` has no receive-side codec registered; a real
  connection round-trip through it would not decode on arrival. The payload-type `Type` cache is
  internal to this overload.

### 5.6 Legacy integer-id `ChannelService` fallback

- **Before / after**: the existing integer-id `ChannelService` path is retained unchanged as
  fallback behind the modern payload channel lookup. This is deliberate parity with the
  pre-w2-13 bridge; no legacy path was removed or rewired this round.

## 6. Real-mod non-regression

Sample jars (read-only) live in
`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\`. The standalone runner is the
scratch script `E:\_puzzle-scratch\w2-13b\tier_b_run_forge_w213b.py` (adapted from the w2-13
runner; ROOT points at this worktree; isolated game dir under
`E:\_puzzle-scratch\w2-13b\tier-b-run-forge-w213b`; unique ports 27813+). The script is
**not committed**.

### 6.1 JEI — `jei-1.21.1-forge-19.76.1.484.jar`

**Before (baseline w2-13)**
Log: `E:\Minecraft-Puzzle-wt\forge-w2-13\conformance\build\tier-b-run-forge-w213\jei-1.21.1-forge-19.76.1.484\server.log`

- `[Puzzle] loading Just Enough Items 19.76.1.484 (jei, Forge)`
- `[Puzzle] initialised jei`
- `Done (4.961s)! For help, type "help"`

**After (this worktree)**
Log: `E:\_puzzle-scratch\w2-13b\tier-b-run-forge-w213b\jei-1.21.1-forge-19.76.1.484\server.log`

- `[Puzzle] loading Just Enough Items 19.76.1.484 (jei, Forge)`
- `[Puzzle] initialised jei`
- `Done (7.278s)! For help, type "help"`
- Runner result: `discovered=True constructed=True world=True`, status success. No
  `NoSuchMethodError` / `NoClassDefFoundError` / `LinkageError` / exception / mod-failure line
  in the log.
- Harness exit code is 1 because the runner kills the server tree after the `Done` marker; the
  mod itself did not fail.

**Conclusion**: JEI remains initialised and reaches `Done`; no regression observed.

### 6.2 Enchdesc — `enchdesc-forge-1.21.1-21.1.11.jar`

- Baseline (w2-13) log: `E:\Minecraft-Puzzle-wt\forge-w2-13\conformance\build\tier-b-run-forge-w213\enchdesc-forge-1.21.1-21.1.11\server.log`
  — `[Puzzle] initialised enchdesc`, `Done (5.115s)!`.
- After log: `E:\_puzzle-scratch\w2-13b\tier-b-run-forge-w213b\enchdesc-forge-1.21.1-21.1.11\server.log`
  — `[Puzzle] loading EnchantmentDescriptions 21.1.11 (enchdesc, Forge)`,
  `[Puzzle] initialised enchdesc`, `Done (5.188s)!`; no mod-failure or exception line.
- No regression observed from the payload-channel changes.

### 6.3 Asteorbar — sample unavailable

The `asteorbar` jar is **not present** in
`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\` this round, so it could not be
re-run. This is recorded as a missing sample, not a pass/fail result.

## 7. Shared kernel changes

**None.** No file under `src/main/java/dev/puzzle/compat/**` or the family kernel
(`dev.puzzle.platform.forge.family.**`) was modified. All additions live in the forge-shim
layer, the standalone selftest, and the refreshed conformance report.

Changed paths in this branch:

- `forge-shim/src/net/minecraftforge/network/simple/handler/SimplePacket.java` (new)
- `forge-shim/src/net/minecraftforge/network/payload/handler/PayloadHandlerProtocol.java` (new)
- `forge-shim/src/net/minecraftforge/network/payload/handler/PayloadHandlerFlow.java` (new)
- `forge-shim/src/net/minecraftforge/network/PayloadHandlerProtocolImpl.java` (new)
- `forge-shim/src/net/minecraftforge/network/PayloadHandlerFlowImpl.java` (new)
- `forge-shim/src/net/minecraftforge/network/PayloadChannelTestHooks.java` (new)
- `forge-shim/src/net/minecraftforge/network/payload/PayloadConnection.java` (modified)
- `forge-shim/src/net/minecraftforge/network/payload/PayloadEntry.java` (modified)
- `forge-shim/src/net/minecraftforge/network/payload/PayloadFlow.java` (modified)
- `forge-shim/src/net/minecraftforge/network/PayloadFlowImpl.java` (modified)
- `forge-shim/src/net/minecraftforge/network/PayloadConnectionImpl.java` (modified)
- `forge-shim/src/net/minecraftforge/network/PayloadProtocolImpl.java` (modified)
- `forge-shim/src/net/minecraftforge/network/PayloadChannelShim.java` (modified)
- `forge-shim/src/net/minecraftforge/network/NetworkProtocol.java` (modified)
- `forge-shim/src/net/minecraftforge/network/ForgePayloadBridge.java` (modified)
- `tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java` (modified)
- `conformance/report.json` (refreshed by conformance run/verify)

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
python tools/conformance.py run --timeout 180 --port 27414
python tools/conformance.py verify
./pdt issues --fail-on P0
./pdt audit
```

Standalone JEI / enchdesc rerun (scratch script, not committed):
`E:\_puzzle-scratch\w2-13b\tier_b_run_forge_w213b.py` (port 27813+, isolated game dir under
`E:\_puzzle-scratch\w2-13b\tier-b-run-forge-w213b`).
