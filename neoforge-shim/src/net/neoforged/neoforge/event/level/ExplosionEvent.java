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
