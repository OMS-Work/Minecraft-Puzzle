/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.fml.config;

import net.minecraftforge.eventbus.api.Event;

/**
 * Forge config lifecycle event contract (mirrors {@code net.minecraftforge.fml.config.IConfigEvent}
 * from fmlcore-1.21.1-52.1.21.jar). Concrete events are {@code ModConfigEvent.Loading} /
 * {@code ModConfigEvent.Reloading}; the static factories exist for API parity.
 */
public interface IConfigEvent {

    ModConfig getConfig();

    static IConfigEvent loading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Loading(config);
    }

    static IConfigEvent reloading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Reloading(config);
    }

    static IConfigEvent unloading(ModConfig config) {
        return new net.minecraftforge.fml.event.config.ModConfigEvent.Reloading(config);
    }

    @SuppressWarnings("unchecked")
    default <T extends Event & IConfigEvent> T self() {
        return (T) this;
    }
}
