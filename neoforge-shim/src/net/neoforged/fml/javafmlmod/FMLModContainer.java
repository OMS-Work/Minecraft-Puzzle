/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.javafmlmod;

import net.neoforged.bus.api.IEventBus;

/** Minimal FMLModContainer surface used by NeoForge mods for event registration. */
public class FMLModContainer extends net.neoforged.fml.ModContainer {

    private final String modId;
    private final IEventBus eventBus;

    public FMLModContainer(String modId, IEventBus eventBus) {
        super(modId);
        this.modId = modId;
        this.eventBus = eventBus;
    }

    public String getModId() {
        return modId;
    }

    public IEventBus getEventBus() {
        return eventBus;
    }
}
