/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 *
 * Self-test for the P4 platform-forge-family skeleton (forge-block refactor plan §5 P4):
 * family descriptor, synthetic-member bridge over kernel.patch.PatchRules, AT bridge contract,
 * dual-bus lifecycle skeleton, and RegistryService freeze model.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilySelfTest.java
 */
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.patch.PatchRule;
import dev.puzzle.kernel.patch.PatchRules;
import dev.puzzle.kernel.patch.ProvidedMember;
import dev.puzzle.kernel.spi.PlatformAdapters;
import dev.puzzle.kernel.spi.RegistryMode;
import dev.puzzle.platform.forge.family.ForgePlatformFamily;
import dev.puzzle.platform.forge.family.bridge.AccessTransformerBridge;
import dev.puzzle.platform.forge.family.bridge.SyntheticMemberBridge;
import dev.puzzle.platform.forge.family.lifecycle.BusKind;
import dev.puzzle.platform.forge.family.lifecycle.DualBus;
import dev.puzzle.platform.forge.family.lifecycle.EventBus;
import dev.puzzle.platform.forge.family.lifecycle.LifecyclePhase;
import dev.puzzle.platform.forge.family.registry.RegistryService;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PlatformForgeFamilySelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    public static void main(String[] args) {
        System.out.println("[platform-forge-family] P4 skeleton self-test");

        // --- A. family descriptor (locked MC 1.21.1 / Forge 52.x, STAGED) ---
        ForgePlatformFamily family = ForgePlatformFamily.instance();
        check("family instance present", family != null);
        check("id = forge", "forge".equals(family.id()));
        check("familyId = forge-family", "forge-family".equals(family.familyId()));
        check("mcVersion locked 1.21.1", "1.21.1".equals(family.mcVersion()));
        check("forge version line locked 52.x", "52.x".equals(family.forgeVersionLine()));
        check("jdk version locked 21", "21".equals(family.jdkVersion()));
        check("registryMode = STAGED", family.registryMode() == RegistryMode.STAGED);
        check("displayName carries version line",
                family.displayName().contains("1.21.1") && family.displayName().contains("52.x"));
        check("matches forge", family.matches("forge"));
        check("does not match neoforge", !family.matches("neoforge"));
        check("does not match null", !family.matches(null));
        check("pipeline stages non-empty (SPI default)", !family.pipelineStages().isEmpty());

        // Coexistence guarantee: the family descriptor is NOT registered into the adapter table.
        boolean registered = false;
        for (var adapter : PlatformAdapters.all()) {
            if (adapter instanceof ForgePlatformFamily) {
                registered = true;
            }
        }
        check("family descriptor not registered in PlatformAdapters", !registered);

        // --- B. synthetic-member bridge delegates to kernel.patch.PatchRules ---
        check("bridge ruleSet delegates to PatchRules.current()",
                SyntheticMemberBridge.ruleSet() == PatchRules.current());
        check("bridge rules mirror kernel rule count",
                SyntheticMemberBridge.rules().size() == PatchRules.current().rules().size());
        List<ClassTransformer> bridgeTransformers = SyntheticMemberBridge.transformers();
        check("bridge transformers mirror kernel transformer count",
                bridgeTransformers.size() == PatchRules.transformers().size());

        String bucketOwner = "net/minecraft/world/item/BucketItem";
        String bucketDesc = "()Lnet/minecraft/world/level/material/Fluid;";
        check("bridge covers Forge BucketItem.getFluid",
                SyntheticMemberBridge.covers("method", bucketOwner, "getFluid", bucketDesc));
        var bucketRule = SyntheticMemberBridge.ruleProviding("method", bucketOwner, "getFluid", bucketDesc);
        check("bridge resolves rule bucketitem-get-fluid",
                bucketRule.isPresent() && "bucketitem-get-fluid".equals(bucketRule.get().id()));
        check("bridge does not claim an unrelated member",
                SyntheticMemberBridge.ruleProviding("method", bucketOwner, "noSuchMember", "()V").isEmpty());

        List<ProvidedMember> members = SyntheticMemberBridge.providedMembers();
        check("bridge exposes non-empty provided-member list", !members.isEmpty());
        boolean membersResolvable = true;
        Set<String> bridgeIds = new HashSet<>();
        for (PatchRule rule : SyntheticMemberBridge.rules()) {
            bridgeIds.add(rule.id());
            for (ProvidedMember m : rule.provides()) {
                membersResolvable &= SyntheticMemberBridge.covers(m.kind(), m.owner(), m.name(), m.desc());
            }
        }
        check("every bridged member resolves via kernel rules", membersResolvable);

        Set<String> kernelIds = new HashSet<>();
        for (PatchRule rule : PatchRules.current().rules()) {
            kernelIds.add(rule.id());
        }
        check("bridge declares no rule ids of its own", bridgeIds.equals(kernelIds));

        List<PatchRule> kmRules = SyntheticMemberBridge.rulesForOwner("net.minecraft.client.KeyMapping");
        check("rulesForOwner finds the KeyMapping rule",
                kmRules.size() == 1 && "keymapping-forge-api".equals(kmRules.get(0).id()));
        check("rulesForOwner returns empty for unknown owner",
                SyntheticMemberBridge.rulesForOwner("com.example.Unknown").isEmpty());

        Map<String, Object> manifest = SyntheticMemberBridge.manifest();
        check("manifest mirrors kernel manifest",
                manifest.get("name").equals(SyntheticMemberBridge.ruleSet().name())
                        && manifest.get("rules") instanceof List<?> l
                        && l.size() == SyntheticMemberBridge.rules().size());
        check("manifest deterministic", manifest.toString().equals(SyntheticMemberBridge.manifest().toString()));

        // --- C. AT bridge parse/apply contract skeleton ---
        List<String> atLines = List.of(
                "# comment line",
                "// another comment",
                "public net.minecraft.world.entity.Entity field_xxx",
                "private net/minecraft/world/level/Level fld_junk ()I",
                "protected net.minecraft.world.entity.Entity",
                "",
                "package-private net.minecraft.world.entity.player.Player fld_default ()Lnet/minecraft/world/entity/player/Player;");
        AccessTransformerBridge.ParseResult parsed = AccessTransformerBridge.parse(atLines);
        check("AT: 4 valid entries parsed", parsed.entries().size() == 4);
        check("AT: comments/blank skipped with no diagnostics", parsed.ok());
        AccessTransformerBridge.AtEntry first = parsed.entries().get(0);
        check("AT: owner normalized to internal form",
                "net/minecraft/world/entity/Entity".equals(first.owner()));
        check("AT: member name kept", "field_xxx".equals(first.name()));
        check("AT: whole-class entry has empty name/desc",
                parsed.entries().get(2).name().isEmpty() && parsed.entries().get(2).desc().isEmpty());
        check("AT: public flag maps to Modifier.PUBLIC",
                first.access().flag() == Modifier.PUBLIC);
        check("AT: package-private flag maps to 0",
                parsed.entries().get(3).access().flag() == 0);

        List<String> badLines = List.of(
                "public",
                "bogus net.minecraft.world.entity.Entity",
                "private ");
        AccessTransformerBridge.ParseResult bad = AccessTransformerBridge.parse(badLines);
        check("AT: malformed lines collected as diagnostics",
                bad.entries().isEmpty() && bad.diagnostics().size() == 3);
        check("AT: parseLine rejects null", AccessTransformerBridge.parseLine(null) == null);
        check("AT: entries list is immutable",
                immutable(parsed.entries()));

        // --- D. dual bus: mod bus / game bus registration, phases, freeze ---
        DualBus buses = new DualBus();
        check("mod bus kind = MOD_BUS", buses.modBus().kind() == BusKind.MOD_BUS);
        check("game bus kind = GAME_BUS", buses.gameBus().kind() == BusKind.GAME_BUS);
        check("bus(MODE_BUS) routes to mod bus", buses.bus(BusKind.MOD_BUS) == buses.modBus());
        check("bus(GAME_BUS) routes to game bus", buses.bus(BusKind.GAME_BUS) == buses.gameBus());

        Object modInstance = new Object();
        Object playerSubscriber = new Object();
        buses.modBus().register(modInstance, "RegisterEvent");
        buses.gameBus().register(playerSubscriber, "PlayerInteractEvent", 10, true);
        check("mod bus holds 1 handler", buses.modBus().size() == 1);
        check("game bus holds 1 handler", buses.gameBus().size() == 1);
        check("mod bus resolves RegisterEvent handler",
                buses.modBus().handlersFor("RegisterEvent").size() == 1
                        && buses.modBus().handlersFor("RegisterEvent").get(0).subscriber() == modInstance);
        check("game bus resolves PlayerInteractEvent handler with priority",
                buses.gameBus().handlersFor("PlayerInteractEvent").size() == 1
                        && buses.gameBus().handlersFor("PlayerInteractEvent").get(0).priority() == 10
                        && buses.gameBus().handlersFor("PlayerInteractEvent").get(0).receiveCancelled());
        check("buses are disjoint: mod bus has no game event",
                buses.modBus().handlersFor("PlayerInteractEvent").isEmpty());
        check("buses are disjoint: game bus has no mod event",
                buses.gameBus().handlersFor("RegisterEvent").isEmpty());

        check("initial phase = CONSTRUCT", buses.phase() == LifecyclePhase.CONSTRUCT);
        buses.advanceTo(LifecyclePhase.REGISTRY);
        check("advanceTo REGISTRY accepted", buses.phase() == LifecyclePhase.REGISTRY);
        boolean backward = false;
        try {
            buses.advanceTo(LifecyclePhase.CONSTRUCT);
        } catch (IllegalStateException e) {
            backward = true;
        }
        check("phase cannot go backward", backward);
        check("REGISTRY is after CONSTRUCT", LifecyclePhase.REGISTRY.isAfter(LifecyclePhase.CONSTRUCT));
        check("phase order follows declaration",
                LifecyclePhase.CONSTRUCT.order() < LifecyclePhase.COMPLETE.order());

        buses.freezeAll();
        check("freezeAll freezes both buses", buses.allFrozen());
        boolean modFrozenReject = false;
        boolean gameFrozenReject = false;
        try {
            buses.modBus().register(new Object(), "UnregisteredEvent");
        } catch (IllegalStateException e) {
            modFrozenReject = true;
        }
        try {
            buses.gameBus().register(new Object(), "UnregisteredGameEvent");
        } catch (IllegalStateException e) {
            gameFrozenReject = true;
        }
        check("frozen mod bus rejects registration", modFrozenReject);
        check("frozen game bus rejects registration", gameFrozenReject);

        // --- E. RegistryService staged/frozen snapshot model ---
        RegistryService<String> registry = new RegistryService<>(RegistryMode.STAGED);
        check("registry mode = STAGED", registry.mode() == RegistryMode.STAGED);
        registry.register("items", "probe_item", "value-a");
        registry.register("items", "probe_block", "value-b");
        registry.register("blocks", "probe_block", "value-c");
        check("staged registrations counted", registry.size() == 3);
        check("lookup finds staged entry",
                registry.lookup("items", "probe_item").isPresent()
                        && "value-a".equals(registry.lookup("items", "probe_item").get().value()));
        check("snapshot empty before freeze", registry.snapshot().isEmpty());

        registry.freeze();
        check("registry frozen", registry.isFrozen());
        var snapshot = registry.snapshot();
        check("snapshot holds all staged entries", snapshot.size() == 3);
        check("snapshot preserves declaration order",
                "probe_item".equals(snapshot.get(0).id())
                        && "probe_block".equals(snapshot.get(1).id())
                        && "probe_block".equals(snapshot.get(2).id()));
        check("snapshot is immutable", immutable(snapshot));
        boolean frozenReject = false;
        try {
            registry.register("items", "late_item", "value-d");
        } catch (IllegalStateException e) {
            frozenReject = true;
        }
        check("post-freeze registration rejected", frozenReject);
        check("lookup still works after freeze",
                registry.lookup("blocks", "probe_block").isPresent());
        registry.freeze();
        check("second freeze idempotent", registry.snapshot().size() == 3);

        System.out.println("[platform-forge-family] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static boolean immutable(List<?> list) {
        try {
            list.add(null);
            return false;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }

    private PlatformForgeFamilySelfTest() {
    }
}
