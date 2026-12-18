/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

/** Replaces the NeoForge hook that fires {@link NewRegistryEvent} before dynamic registries exist. */
public final class NewRegistryDriver {

    private NewRegistryDriver() {
    }

    public static synchronized void fire() {
        try {
            Class.forName("net.neoforged.neoforge.common.NeoForgeMod", true, NewRegistryDriver.class.getClassLoader());
        } catch (Throwable failure) {
            System.out.println("[Puzzle] NeoForgeMod init failed: " + failure);
        }
        NewRegistryEvent event = new NewRegistryEvent();
        for (net.minecraft.core.Registry<?> registry : NeoForgeRegistries.builtinRegistries()) {
            event.register(registry);
        }
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(event);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] new registry event failed for " + container.getModId()
                        + ": " + failure);
            }
        }
        event.fill();
    }
}
