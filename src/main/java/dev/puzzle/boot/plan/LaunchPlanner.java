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
 */
package dev.puzzle.boot.plan;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.AdapterRegistry;
import dev.puzzle.adapter.ModDescriptor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Orchestrates discovery, access-widener setup, classpath assembly and mixin config collection. */
public final class LaunchPlanner {

    private LaunchPlanner() {
    }

    public static LaunchPlan plan(BootstrapContext ctx) throws IOException {
        long discoveryStart = System.nanoTime();
        AdapterContext context = new AdapterContext(ctx.gameJar(), ctx.gameDir(),
                ctx.gameDir().resolve(".puzzle"), ctx.mcVersion());
        dev.puzzle.shim.FabricLoaderShim.setGame(ctx.gameJar(), ctx.mcVersion());
        // Access wideners must be known (and their mappings composed) before any game class loads.
        try {
            dev.puzzle.adapter.fabric.FabricMappings.ensure(context);
        } catch (Throwable ignored) {
        }
        dev.puzzle.aw.AccessWidener.scan(ctx.modsDir());
        // Built-in widening for vanilla members several mods access directly.
        dev.puzzle.aw.AccessWidener.register("""
accessWidener v2 named
accessible field net/minecraft/world/item/CreativeModeTabs SPAWN_EGGS
accessible field net/minecraft/world/item/CreativeModeTabs BUILDING_BLOCKS
accessible field net/minecraft/world/item/CreativeModeTabs COLORED_BLOCKS
accessible field net/minecraft/world/item/CreativeModeTabs NATURAL_BLOCKS
accessible field net/minecraft/world/item/CreativeModeTabs FUNCTIONAL_BLOCKS
accessible field net/minecraft/world/item/CreativeModeTabs REDSTONE_BLOCKS
accessible field net/minecraft/world/item/CreativeModeTabs HOTBAR
accessible field net/minecraft/world/item/CreativeModeTabs SEARCH
accessible field net/minecraft/world/item/CreativeModeTabs TOOLS_AND_UTILITIES
accessible field net/minecraft/world/item/CreativeModeTabs COMBAT
accessible field net/minecraft/world/item/CreativeModeTabs FOOD_AND_DRINKS
accessible field net/minecraft/world/item/CreativeModeTabs INGREDIENTS
accessible field net/minecraft/world/item/CreativeModeTabs CREATIVE_INVENTORY_TABS
accessible method net/minecraft/world/level/levelgen/feature/stateproviders/BlockStateProviderType <init> (Lcom/mojang/serialization/MapCodec;)V
accessible method net/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacerType <init> (Lcom/mojang/serialization/MapCodec;)V
accessible method net/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacerType <init> (Lcom/mojang/serialization/MapCodec;)V
accessible method net/minecraft/world/level/levelgen/feature/rootplacers/RootPlacerType <init> (Lcom/mojang/serialization/MapCodec;)V
""");
        AdapterRegistry.Outcome outcome = new AdapterRegistry().discover(ctx.modsDir(), context);
        for (String note : outcome.notes()) {
            System.out.println("[Puzzle] " + note);
        }
        List<ModDescriptor> mods = outcome.mods();
        long discoveryMs = (System.nanoTime() - discoveryStart) / 1_000_000;

        Classpath classpath = ClasspathBuilder.build(ctx.gameJar(), ctx.modsDir(), ctx.gameDir(),
                mods, outcome.mergedJars(), context);

        java.util.Set<String> mixinConfigs = new java.util.LinkedHashSet<>(mods.stream()
                .flatMap(mod -> mod.mixins().stream())
                .toList());
        // Fabric API modules are bundled as nested jars and skipped as top-level mod descriptors, but their classes (and therefore their mixins) are on the classpath.
        String side = System.getProperty("puzzle.side", "server");
        for (Path nested : classpath.nested()) {
            try {
                dev.puzzle.adapter.fabric.FabricMeta meta = dev.puzzle.adapter.fabric.FabricMeta.read(nested);
                String env = meta.environment();
                if (("client".equals(env) && !"client".equals(side))
                        || ("server".equals(env) && "client".equals(side))) {
                    continue;
                }
                mixinConfigs.addAll(meta.mixins());
            } catch (Throwable ignored) {
            }
        }
        List<String> mixinConfigList = List.copyOf(mixinConfigs);

        return new LaunchPlan(ctx, classpath.urls(), classpath.localClasses(), mods,
                classpath.nested(), mixinConfigList, discoveryMs);
    }
}
