/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.level;

import net.neoforged.bus.api.Event;

/** Level lifecycle event. */
public class LevelEvent extends Event {

    public static class Save extends LevelEvent {
    }

    public static class Load extends LevelEvent {
    }

    public static class Unload extends LevelEvent {
    }
}
