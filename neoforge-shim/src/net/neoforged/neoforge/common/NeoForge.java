/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.neoforged.bus.api.EventBus;
import net.neoforged.bus.api.IEventBus;

/** The game bus mods attach to in NeoForge. */
public final class NeoForge {

    public static final IEventBus EVENT_BUS = new EventBus();

    private NeoForge() {
    }
}
