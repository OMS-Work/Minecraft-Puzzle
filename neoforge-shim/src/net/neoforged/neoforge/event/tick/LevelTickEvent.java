/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.tick;

import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;

/** Level tick event. */
public class LevelTickEvent extends Event {

    private final Level level;

    public LevelTickEvent(Level level) {
        this.level = level;
    }

    public Level getLevel() {
        return level;
    }

    public static class Pre extends LevelTickEvent {
        public Pre(Level level) {
            super(level);
        }
    }

    public static class Post extends LevelTickEvent {
        private final boolean hasTime;

        public Post(Level level) {
            this(level, true);
        }

        public Post(Level level, boolean hasTime) {
            super(level);
            this.hasTime = hasTime;
        }

        /** Whether the level's time actually advanced for this tick. */
        public boolean hasTime() {
            return hasTime;
        }
    }
}
