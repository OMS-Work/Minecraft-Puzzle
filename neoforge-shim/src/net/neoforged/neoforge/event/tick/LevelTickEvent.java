/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
