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

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

/** Fires {@link RegisterSpriteSourceTypesEvent} and installs the types into vanilla's atlas table. */
public final class SpriteSourcesDriver {

    private SpriteSourcesDriver() {
    }

    @SuppressWarnings("unchecked")
    public static void fire() {
        if (!"client".equals(System.getProperty("puzzle.side"))) {
            return;
        }
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(new RegisterSpriteSourceTypesEvent());
            } catch (Throwable failure) {
                System.err.println("[Puzzle] sprite source event failed for "
                        + container.getModId() + ": " + failure);
            }
        }
        var registrations = RegisterSpriteSourceTypesEvent.registrations();
        if (registrations.isEmpty()) {
            return;
        }
        try {
            Class<?> sources = Class.forName("net.minecraft.client.renderer.texture.atlas.SpriteSources");
            java.lang.reflect.Field types = sources.getDeclaredField("TYPES");
            types.setAccessible(true);
            Object table = types.get(null);
            java.lang.reflect.Method put = table.getClass().getMethod("put", Object.class, Object.class);
            for (var entry : registrations.entrySet()) {
                put.invoke(table, entry.getKey(), entry.getValue());
            }
            System.out.println("[Puzzle] sprite source types: " + registrations.size() + " registered");
        } catch (Throwable failure) {
            System.err.println("[Puzzle] could not install sprite source types: " + failure);
        }
    }
}
