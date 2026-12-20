# Forge w2-15 — Bookshelf remaining failed sample: API service shim + Forge ingredient registry

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

- Branch: `longtail/forge-w2-15`
- Baseline integration commit: `6b38d8b5f935eb6593e624b19f6fa2128e3c78bb`
- Scope: drive the real `Bookshelf-forge-1.21.1-21.1.60` sample from `entered_world=false` (game exited before
  the first tick) to world entry with no mod-level lifecycle failure. All functional additions live in the
  forge-shim layer; no shared-family kernel source (`src/main/java/dev/puzzle/compat/**`,
  `dev.puzzle.platform.forge.family.**`) was modified.

## 1. Reference survey (Forge 52.1.21, 1.21.1)

Reference classes were inspected with `javap -p -s -c` against:

- read-only sample jar: `E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods-r9\Bookshelf-forge-1.21.1-21.1.60.jar`
- extracted Forge 52.1.21 reference: `E:\_puzzle-scratch\w2-4\forge-ref`
- Puzzle runtime game jar: `run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`

The Bookshelf service locator shape (1.21.1 / 21.1.60), recovered from the sample bytecode:

- `net.darkhax.bookshelf.common.api.service.Services`
  - `PLATFORM`: `IPlatformHelper`
  - `CONTENT_PROVIDERS`: `CachedSupplier<List<IContentProvider>>`
  - `GAMEPLAY`: `IGameplayHelper`
  - `NETWORK`: `INetworkHandler`
  - `load(Class)`, `loadMany(Class)`, service discovery through the thread-context classloader.
- `net.darkhax.bookshelf.common.api.function.CachedSupplier<T>`: delegate + cached flag + cached value;
  `get()` / `invalidate()` / `isCached()` / `ifCached()` / `ifPresent()` / `apply()`; static
  `singleton(T)`, `cache(Supplier)`, `of(Registry, ...)`.
- `net.darkhax.bookshelf.common.api.data.conditions.ConditionType`: record
  `(ResourceLocation id, MapCodec<? extends ILoadCondition> codec)`.
- Forge ingredient serializer registry (reference `net.minecraftforge.common.crafting.ingredients`):
  - `IIngredientSerializer<T extends Ingredient>`: `codec()`, `write(RegistryFriendlyByteBuf, T)`,
    `read(RegistryFriendlyByteBuf)`.
  - `AbstractIngredient`: abstract `isSimple()`, `serializer()` (Forge's own base extends `Ingredient`;
    see limitation §6.1).
- `ForgeRegistries.Keys.INGREDIENT_SERIALIZERS` is a `ResourceKey<Registry<IIngredientSerializer<?>>>`
  at location `forge:ingredient_serializers`; `ForgeRegistries.INGREDIENT_SERIALIZERS` is the matching
  registry holder.

The sample's own service providers (`META-INF/services`) resolve to
`ForgeNetworkHandler`, `BookshelfContent`, `ForgeGameplayHelper`, `ForgePlatformHelper`,
`ForgeRenderHelper`. `BookshelfContent.registerIngredientTypes` registers the
`false` / `all` / `either` / `mod_id` / `block_tag` ingredient codecs through the
`RegisterIngredient` registrar; the `ForgeMod` register handler compares the register-event key to
`Keys.INGREDIENT_SERIALIZERS` and registers the resulting `IIngredientSerializer` via the
`RegisterEvent.RegisterHelper`.

## 2. Implemented classes

### New forge-shim files

| File | Role |
| --- | --- |
| `api/function/CachedSupplier.java` | Lazy holder mirroring the Bookshelf shape (`get`/`invalidate`/`isCached`/`ifCached`/`ifPresent`/`apply`, `singleton`/`cache`/`of`). |
| `api/function/TriConsumer.java` | `TriConsumer` functional interface used by the registrar records. |
| `api/PhysicalSide.java` | Physical-side enum (`SERVER`/`CLIENT`) for the platform helper. |
| `api/ModEntry.java` | Lightweight loaded-mod entry descriptor. |
| `api/util/IGameplayHelper.java` | Gameplay helper service interface (no-op default where the mod supplies an implementation). |
| `api/network/INetworkHandler.java`, `network/IPacket.java`, `network/Destination.java` | Network service type surface for `Services.NETWORK`. |
| `api/registry/IContentProvider.java` | Content-provider interface; every method defaults to no-op so a Bookshelf-dependent add-on without the library still resolves. |
| `api/data/conditions/ILoadCondition.java`, `ConditionType.java` | Load-condition marker and codec-holder record (`ResourceLocation id`, `MapCodec`). |
| `api/data/ingredient/IngredientLogic.java` | Per-ingredient behaviour contract consumed by the mod's concrete ingredient. |
| `api/data/loot/PoolTarget.java`, `data/loot/modifiers/LootPoolAddition.java` | Loot-pool target / addition registrar shapes. |
| `api/entity/villager/MerchantTier.java`, `loot/LootPoolEntryDescriber.java` | Villager-trade tier and loot-entry describer registrar shapes. |
| `api/registry/register/Register.java` | Generic registrar (`add(ResourceLocation, Object)`). |
| `api/registry/register/RegisterItem.java` | Item registrar shape. |
| `api/registry/register/RegisterRecipeType.java` | Recipe-type registrar shape. |
| `api/registry/register/RegisterVillagerTrades.java` | Villager-trades registrar (`getVillagerTrades` / `getCommonWanderingTrades` / `getRareWanderingTrades`). |
| `api/registry/register/MenuRegister.java` | Menu registrar with `ClientMenuFactory<T>` inner interface. |
| `api/registry/register/RegisterMenuScreen.java` | Menu-screen registrar with `ScreenFactory<M, U>` inner interface. |
| `api/registry/register/ArgumentRegister.java` | Command-argument registrar shape. |
| `api/registry/register/ItemComponentRegister.java` | Item-component registrar shape. |
| `api/registry/register/RegisterBlockEntityRenderer.java` | Block-entity renderer registrar shape. |
| `api/registry/register/RegisterCatVariant.java` | Cat-variant registrar shape. |
| `api/registry/register/RegisterIngredient.java` | Ingredient-type registrar record (`owner`, `TriConsumer`); `add` is a no-op on the dedicated-server path. |
| `api/registry/register/RegisterItemTab.java` | Creative-tab registrar shape. |
| `api/registry/register/RegisterLootDescription.java` | Loot-description registrar (`registryFunc`). |
| `api/registry/register/RegisterLootPoolAdditions.java` | Loot-pool-addition registrar with `RegisterFunc` inner interface. |
| `api/registry/register/RegisterPacket.java` | Packet registrar shape. |
| `api/registry/register/RegisterParticleProviders.java` | Particle-provider registrar with `SimpleParticleProviderBuilder` inner interface. |
| `api/registry/register/RegisterParticleTypes.java` | Particle-type registrar shape. |
| `api/registry/register/RegisterPotPatterns.java` | Pot-pattern registrar shape. |
| `net/minecraftforge/common/crafting/ingredients/IIngredientSerializer.java` | Forge serializer interface (codec / write / read). |
| `net/minecraftforge/common/crafting/ingredients/AbstractIngredient.java` | Abstract base exposing `isSimple()` / `serializer()`; see limitation §6.1. |

### Modified forge-shim files

- `api/service/Services.java`: rewritten to the real four-field shape. `PLATFORM` falls back to a
  neutral dedicated-server `FallbackPlatformHelper` when no `IPlatformHelper` provider ships;
  `GAMEPLAY` / `NETWORK` resolve to `null` when absent (rather than throwing during bootstrap);
  `CONTENT_PROVIDERS` is a `CachedSupplier` over `loadMany(IContentProvider.class)`. Service discovery
  uses `ServiceLoader.load(service)` on the thread-context classloader so providers packaged inside the
  mod jar are visible.
- `api/util/IPlatformHelper.java`: expanded to the 1.21.1 / 21.1.60 method set consumed by the fallback
  helper (`getGamePath` / `getConfigPath` / `getModsPath` / `isModLoaded` / `isDevelopmentEnvironment` /
  `getPhysicalSide` / `getLoadedMods` / `isTestingEnvironment` / `getName` / `unsafeRegisterMenu`).
- `net/minecraftforge/registries/DeferredRegister.java`: added `RegistryHolder<V>` (`Supplier<IForgeRegistry<V>>`)
  backed by an in-memory `MemoryRegistry<V>`; used for the Forge-added ingredient serializer registry.
- `net/minecraftforge/registries/ForgeRegistries.java`: added `INGREDIENT_SERIALIZERS` holder and
  `Keys.INGREDIENT_SERIALIZERS` (`ResourceKey<Registry<IIngredientSerializer<?>>>` at
  `forge:ingredient_serializers`).

## 3. Kernel self-test

New test: `tools/kernel_selftest/BookshelfShimSelfTest.java` (23 checks, 0 failed), registered in
`tools/kernel_gate.sh` after the existing client-only-guard self-test.

Assertions (after-shape; the baseline either lacked the symbol or had a mismatched shape):

- `Services.PLATFORM` is non-null; `Services.CONTENT_PROVIDERS` is a `CachedSupplier` whose `get()`
  returns a `List`; `GAMEPLAY` / `NETWORK` fields resolve; `loadMany` returns a `List`.
- `CachedSupplier.singleton` holds the supplied value and caches after `get()`; a `cache` supplier
  starts uncached, resolves on `get()`, caches, and `invalidate()` clears the cached flag.
- `ConditionType.id()` round-trips a `ResourceLocation`; the record exposes a `codec()` accessor.
- `Keys.INGREDIENT_SERIALIZERS` is a `ResourceKey` at `forge:ingredient_serializers`;
  `ForgeRegistries.INGREDIENT_SERIALIZERS` is a `Supplier` whose supplied value is an `IForgeRegistry`.
- `IIngredientSerializer` is an interface; `AbstractIngredient` is abstract and declares `isSimple()`
  and `serializer()`.

The test bootstraps the vanilla registries (`SharedConstants.tryDetectVersion()` +
`Bootstrap.bootStrap()`) before touching `ForgeRegistries.<clinit>`, matching the standalone
payload-channel / fluid-item self-tests.

## 4. Gate results (worktree `forge-w2-15`)

| Gate | Command | Result |
| --- | --- | --- |
| Build | `./build.sh` | **EXIT 0** (`built build/puzzle.jar`; demo/loader mods packaged) |
| Kernel gate | `./tools/kernel_gate.sh` | **EXIT 0**, 815 checks, 0 failed |
| Conformance build | `python tools/conformance.py build` | EXIT 0; compiled=8 skipped=0 |
| Conformance run | `python tools/conformance.py run --port 27415` | EXIT 0; server reached `Done` |
| Conformance verify | `python tools/conformance.py verify` | **8/8 PASS**, pass=8 skip=0 fail=0 |
| PDT issues | `./pdt issues --fail-on P0` | **EXIT 0**; P0=0 P1=0 P2=0, no issues matched |
| PDT audit | `./pdt audit` | **EXIT 0**; problems=0 (86 tools, 1194 java files, 220 compat classes) |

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
| platform-forge-eventbus-semantics | 28 |
| kernel client-only-guard | 11 |
| bookshelf-shim (new) | 23 |

`conformance/report.json` was refreshed by the conformance run/verify and committed with this round.

## 5. Bookshelf before → after

Sample jar (read-only):
`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods-r9\Bookshelf-forge-1.21.1-21.1.60.jar`

### Before (round11 integration baseline)

Baseline log:
`E:\Minecraft-Puzzle-wt\forge-integration-3\conformance\build\tier-b-run-forge-int3\Bookshelf-forge-1.21.1-21.1.60\server.log`

```
[Puzzle] game exited with java.lang.NoSuchFieldError: Class
  net.darkhax.bookshelf.common.api.service.Services does not have member field
  'net.darkhax.bookshelf.common.api.function.CachedSupplier CONTENT_PROVIDERS'
java.lang.NoSuchFieldError: Class net.darkhax.bookshelf.common.api.service.Services
  does not have member field 'net.darkhax.bookshelf.common.api.function.CachedSupplier CONTENT_PROVIDERS'
```

Status: `entered_world=false`, `constructed=false`, exited before the first tick (elapsed ~22–26 s).

### Intermediate blockers resolved this round (scratch runs under `E:\_puzzle-scratch\w2-15\run`)

1. **`Services.CONTENT_PROVIDERS` missing** — the baseline `Services` only exposed a minimal
   `PLATFORM` fallback. Resolved by the four-field `Services` + `CachedSupplier` mirror (§2).
2. **`ConditionType` shape** — the condition-type record originally carried a plain `String` id; the
   sample resolves `ConditionType.id(): ResourceLocation` and a codec accessor. Resolved by the
   `(ResourceLocation id, MapCodec<? extends ILoadCondition> codec)` record.
3. **Forge ingredient serializer registry key** — `ForgeRegistries$Keys.INGREDIENT_SERIALIZERS` and
   `ForgeRegistries.INGREDIENT_SERIALIZERS` were absent. Resolved by the `ResourceKey` +
   `RegistryHolder` in the Forge registry shim (§2).

### After (this round, final)

Log: `E:\_puzzle-scratch\w2-15\run\Bookshelf-forge-1.21.1-21.1.60\server.log`

- `[Puzzle] initialised bookshelf` (log line 572).
- `Loaded 1290 recipes`, `Loaded 1399 advancements` (lines 649–650).
- `Done (4.999s)! For help, type "help"` (line 689).
- Runner result: `entered_world=true`, `mod_fail=false` (`mod_fail_lines=[]`; no `NoSuchFieldError` /
  `NoSuchMethodError` / `NoClassDefFoundError` / `LinkageError` on the mod lifecycle).
- The process exit code reported by the harness is `1` because the runner kills the server tree after
  the `Done` marker; the mod itself did not fail (same convention as the other Tier B samples in the
  round11 matrix).

## 6. Residual gaps and honest limitations

### 6.1 Forge `AbstractIngredient` superclass link not reproduced

Puzzle's vanilla `Ingredient` is `final` with only `private` constructors, so a Java subclass cannot be
expressed against this game jar the way the real Forge `AbstractIngredient extends Ingredient` is. The
shim `AbstractIngredient` models the Forge API surface (`isSimple()`, `serializer()`) rather than
inheriting from `Ingredient`. The mod's concrete `ForgeIngredient` ships in the mod jar and carries its
own behaviour; on the dedicated-server fresh-boot path Bookshelf custom ingredients are not decoded, so
the missing `Ingredient` superclass link is not exercised. If a later recipe/loot JSON actually
instantiates a Bookshelf custom ingredient, a kernel-side ingredient adapter would be required.

### 6.2 Forge-specific `MixinLootPool` shadow field does not resolve

`bookshelf.forge.mixins.json:patch.loot.MixinLootPool` shadows a static `Codec<LootPool>` field named
`CONDITIONAL_CODEC`. The Puzzle runtime `LootPool` exposes only `CODEC` (verified against the game jar);
the mixin carries no refmap, so the sponge preprocessor validates the shadow name verbatim and reports:

```
InvalidMixinException: @Shadow field CONDITIONAL_CODEC was not located in the target class
  net.minecraft.world.level.storage.loot.LootPool. No refMap loaded.
```

The kernel mixin quarantine catches the apply failure and skips that mixin (log line 542:
`mixin skipped after apply failure: bookshelf.forge.mixins.json:patch.loot.MixinLootPool`). The common
`bookshelf.mixins.json:patch.loot.MixinLootPool` still applies the `FingerprintCodec` wrapper to `CODEC`,
so the fingerprint-telemetry intent is retained on the vanilla-mapping path. This forge-variant shadow
was not bound to a synthetic kernel field (fragile clinit ordering, and it is not a real member of the
Puzzle runtime class); it is recorded here as a compatibility residual.

### 6.3 Accessor mixins load untransformed

Fourteen Bookshelf accessor mixins (`AccessorEntity`, `AccessorCropBlock`,
`AccessorBaseContainerBlockEntity`, `AccessSimpleParticleType`, `AccessorBannerBlockEntity`,
`AccessorLootPoolSingletonContainer`, `AccessorLootItem`, `AccessorNestedLootTable`, `AccessorLootTable`,
`AccessorLootPool`, `AccessorDynamicLoot`, `AccessorTagEntry`, `AccessorCompositeEntryBase`,
`AccessorRecipeManager`) raise the sponge `IllegalClassLoadError: ... cannot be referenced directly` and
load untransformed. This is the same class of accessor warning tolerated by other passing Forge samples
in the round11 matrix (e.g. Clumps, wthit); it does not block world entry, and the accessor-backed
helpers are not invoked on the dedicated-server boot path. Resolving the accessor direct-reference
loading is a broader mixin-engine work item, not a Bookshelf-specific blocker.

### 6.4 Tier B matrix harness

The conformance verify gate counts Tier A probes only. The Bookshelf Tier B entry is exercised by the
standalone scratch runner (`E:\_puzzle-scratch\w2-15\tier_b_run_forge_w215.py`, port 27815+, isolated
game dir under `E:\_puzzle-scratch\w2-15\run`); this script and its unpacked jar are not committed.

## 7. Shared kernel changes

None. No file under `src/main/java/dev/puzzle/compat/**` or the family kernel
(`dev.puzzle.platform.forge.family.**`) was modified. All additions live in the forge-shim layer, the new
standalone selftest, the gate script registration, and the refreshed conformance report.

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
python tools/conformance.py run --port 27415
python tools/conformance.py verify
./pdt issues --fail-on P0
./pdt audit
```

Standalone Bookshelf rerun (scratch script, not committed):
`E:\_puzzle-scratch\w2-15\tier_b_run_forge_w215.py` (port 27815+, isolated game dir under
`E:\_puzzle-scratch\w2-15\run`).
