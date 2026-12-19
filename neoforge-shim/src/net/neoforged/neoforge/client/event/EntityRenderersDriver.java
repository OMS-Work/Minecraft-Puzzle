/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.util.Map;

/** Fires {@link EntityRenderersEvent} on every mod bus and installs the collected renderers into the vanilla static maps, replacing the NeoForge patches to those classes. */
public final class EntityRenderersDriver {

    private EntityRenderersDriver() {
    }

    public static void fire() {
        if (!"client".equals(System.getProperty("puzzle.side"))) {
            return;
        }
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            System.out.println("[Puzzle] entity renderer events: " + container.getModId());
            try {
                bus.post(new EntityRenderersEvent.RegisterLayerDefinitions());
                bus.post(new EntityRenderersEvent.RegisterRenderers());
            } catch (Throwable failure) {
                System.err.println("[Puzzle] entity renderer events failed for "
                        + container.getModId() + ": " + failure);
            }
        }
        SpriteSourcesDriver.fire();
        install();
        System.out.println("[Puzzle] entity renderers: " + RendererRegistry.ENTITY_RENDERERS.size()
                + " entity, " + RendererRegistry.BLOCK_ENTITY_RENDERERS.size()
                + " block entity, " + RendererRegistry.LAYERS.size() + " model layer(s)");
        if (Boolean.getBoolean("puzzle.debug.entityprobe")) {
            for (Object key : RendererRegistry.ENTITY_RENDERERS.keySet()) {
                String text = String.valueOf(key);
                if (text.contains("dragonsurvival") || text.contains("changed")) {
                    System.out.println("[Puzzle] entity renderer key: " + text);
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void install() {
        try {
            Field entity = EntityRenderers.class.getDeclaredField("PROVIDERS");
            entity.setAccessible(true);
            for (Object entry : RendererRegistry.ENTITY_RENDERERS.entrySet()) {
                Map.Entry<?, ?> pair = (Map.Entry<?, ?>) entry;
                if (pair.getKey() != null && pair.getValue() != null) {
                    ((Map) entity.get(null)).put(pair.getKey(), pair.getValue());
                }
            }
            if (Boolean.getBoolean("puzzle.debug.entityprobe")) {
                Object providers = entity.get(null);
                long dragon = ((Map<?, ?>) providers).keySet().stream()
                        .filter(key -> String.valueOf(key).contains("dragonsurvival")).count();
                System.out.println("[Puzzle] entity renderer providers: " + ((Map<?, ?>) providers).size()
                        + ", dragonsurvival=" + dragon);
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] could not install entity renderers: " + failure);
        }
        try {
            Field blockEntity = BlockEntityRenderers.class.getDeclaredField("PROVIDERS");
            blockEntity.setAccessible(true);
            for (Object entry : RendererRegistry.BLOCK_ENTITY_RENDERERS.entrySet()) {
                Map.Entry<?, ?> pair = (Map.Entry<?, ?>) entry;
                if (pair.getKey() != null && pair.getValue() != null) {
                    ((Map) blockEntity.get(null)).put(pair.getKey(), pair.getValue());
                }
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] could not install block entity renderers: " + failure);
        }
    }
}
