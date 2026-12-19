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

/** Fires {@link RegisterEvent} once per built-in registry on every mod's event bus. NeoForge does this from its registry manager during {@code BuiltInRegistries.bootStrap()}. */
public final class RegisterEventDriver {

    private static final Set<net.minecraft.resources.ResourceLocation> FIRED = new LinkedHashSet<>();
    private static final Map<net.minecraft.resources.ResourceLocation, List<Runnable>> QUEUED =
            new LinkedHashMap<>();

    private RegisterEventDriver() {
    }

    /** Defers a registration that arrived on the wrong registry's event until that registry's own event has fired, so cross-registry dependencies (a BlockItem resolving its Block, for example) always see… */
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


    /** NeoForge's GameData registration order: data components/attributes/armor materials first (block and item creators resolve those holders while being built), then block, then item, then everything else. */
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
        // NeoForge fires BlockEntityTypeAddBlocksEvent after block entity types are registered, letting mods append valid blocks to a shared type.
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
