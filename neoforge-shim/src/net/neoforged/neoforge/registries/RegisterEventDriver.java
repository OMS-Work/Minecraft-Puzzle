/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fires {@link RegisterEvent} once per built-in registry on every mod's event bus.
 *
 * <p>NeoForge does this from its registry manager during {@code BuiltInRegistries.bootStrap()}.
 * Puzzle never fired it, so every mod that registers through Registrate (the whole Create
 * ecosystem) ended up with null entries in the creative menu.</p>
 */
public final class RegisterEventDriver {

    private static final Set<net.minecraft.resources.ResourceLocation> FIRED = new LinkedHashSet<>();
    private static final Map<net.minecraft.resources.ResourceLocation, List<Runnable>> QUEUED =
            new LinkedHashMap<>();

    private RegisterEventDriver() {
    }

    /**
     * Defers a registration that arrived on the wrong registry's event until that registry's own
     * event has fired, so cross-registry dependencies (a BlockItem resolving its Block, for example)
     * always see the earlier registry populated.
     */
    public static void defer(net.minecraft.resources.ResourceLocation registryId, Runnable task) {
        if (registryId == null) {
            return;
        }
        if (FIRED.contains(registryId)) {
            task.run();
            return;
        }
        QUEUED.computeIfAbsent(registryId, k -> new ArrayList<>()).add(task);
    }

    private static void drain(net.minecraft.resources.ResourceLocation registryId) {
        List<Runnable> tasks = QUEUED.remove(registryId);
        if (tasks == null) {
            return;
        }
        for (Runnable task : tasks) {
            try {
                task.run();
            } catch (Throwable failure) {
                System.err.println("[Puzzle] deferred registration failed for "
                        + registryId + ": " + failure);
            }
        }
    }


    /**
     * NeoForge's GameData registration order: data components/attributes/armor materials first
     * (block and item creators resolve those holders while being built), then block, then item,
     * then everything else. Wrong order makes registrate rows throw while materialising a value,
     * which silently drops every later entry of that row.
     */
    private static int rank(ResourceKey<Registry<?>> key) {
        String path = key.location().getPath();
        switch (path) {
            case "data_component_type":
                return 0;
            case "attribute":
                return 1;
            case "armor_material":
                return 3;
            case "fluid":
                return 2;
            case "block":
                return 4;
            case "block_entity_type":
                return 5;
            case "item":
                return 6;
            default:
                return 7;
        }
    }

    @SuppressWarnings("unchecked")
    public static void fire() {
        System.out.println("[Puzzle] register event driver: start");
        int itemsBefore = BuiltInRegistries.ITEM.size();
        int blocksBefore = BuiltInRegistries.BLOCK.size();
        int registries = 0;
        int delivered = 0;
        List<Map.Entry<ResourceKey<Registry<?>>, ? extends Registry<?>>> ordered =
                new ArrayList<>(((Registry<Registry<?>>) BuiltInRegistries.REGISTRY).entrySet());
        ordered.sort((a, b) -> Integer.compare(rank(a.getKey()), rank(b.getKey())));
        for (Map.Entry<ResourceKey<Registry<?>>, ? extends Registry<?>> entry : ordered) {
            registries++;
            FIRED.add(entry.getKey().location());
            RegisterEvent event = new RegisterEvent((ResourceKey) entry.getKey(), entry.getValue());
            for (ModContainer container : ModList.get().getMods()) {
                IEventBus bus = container.getEventBus();
                if (bus == null) {
                    continue;
                }
                if (Boolean.getBoolean("puzzle.debug.registry")
                        && bus instanceof net.neoforged.bus.api.EventBus concrete) {
                    System.out.println("[Puzzle] deliver " + entry.getKey().location()
                            + " -> " + container.getModId()
                            + " listeners=" + concrete.listenerCount(RegisterEvent.class));
                }
                try {
                    bus.post(event);
                    delivered++;
                } catch (Throwable failure) {
                    System.err.println("[Puzzle] register event for "
                            + entry.getKey().location() + " failed for "
                            + container.getModId() + ": " + failure);
                }
            }
            drain(entry.getKey().location());
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                String path = entry.getKey().location().getPath();
                if (path.equals("block_entity_type") || path.equals("block") || path.equals("item")) {
                    System.out.println("[Puzzle] registry " + path + " size=" + entry.getValue().size());
                }
            }
        }
        for (net.minecraft.resources.ResourceLocation remaining : new ArrayList<>(QUEUED.keySet())) {
            drain(remaining);
        }
        // NeoForge fires BlockEntityTypeAddBlocksEvent after block entity types are registered,
        // letting mods append valid blocks to a shared type. Registrate's BlockEntityBuilder relies
        // on this when a type is registered before all of its blocks (the "can't place block" crash).
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(new net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent());
            } catch (Throwable failure) {
                System.err.println("[Puzzle] BlockEntityTypeAddBlocksEvent failed for "
                        + container.getModId() + ": " + failure);
            }
        }
        System.out.println("[Puzzle] fired register events for " + registries
                + " registr" + (registries == 1 ? "y" : "ies") + " (" + delivered + " deliveries);"
                + " items " + itemsBefore + "->" + BuiltInRegistries.ITEM.size()
                + ", blocks " + blocksBefore + "->" + BuiltInRegistries.BLOCK.size());
    }
}
