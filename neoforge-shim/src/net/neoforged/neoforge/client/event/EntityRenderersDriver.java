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
