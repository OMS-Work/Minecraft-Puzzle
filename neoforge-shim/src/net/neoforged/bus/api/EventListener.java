/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.bus.api;

/** Listener handle shape used by the NeoForge event-bus API. */
public interface EventListener {
    void invoke(Event event);

    default EventPriority getPriority() {
        return EventPriority.NORMAL;
    }
}
