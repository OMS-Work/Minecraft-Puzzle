/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.level;

import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;

/** Base class for explosion-related level events. */
public class ExplosionEvent extends Event {

    private final Level level;

    public ExplosionEvent(Level level) {
        this.level = level;
    }

    public Level getLevel() {
        return level;
    }

    public static class Detonate extends ExplosionEvent {

        private final Object explosion;

        public Detonate(Level level, Object explosion) {
            super(level);
            this.explosion = explosion;
        }

        public Object getExplosion() {
            return explosion;
        }
    }
}
