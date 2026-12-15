/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot.plan;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.AdapterRegistry;
import dev.puzzle.adapter.ModDescriptor;

import java.io.IOException;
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

        List<String> mixinConfigs = mods.stream()
                .flatMap(mod -> mod.mixins().stream())
                .distinct()
                .toList();

        return new LaunchPlan(ctx, classpath.urls(), classpath.localClasses(), mods,
                classpath.nested(), mixinConfigs, discoveryMs);
    }
}
