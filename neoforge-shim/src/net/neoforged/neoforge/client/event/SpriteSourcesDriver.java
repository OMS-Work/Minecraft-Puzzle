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
