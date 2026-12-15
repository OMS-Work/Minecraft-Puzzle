/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
