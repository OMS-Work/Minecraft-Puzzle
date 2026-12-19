/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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
