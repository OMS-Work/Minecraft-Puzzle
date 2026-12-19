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

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.Event;

/** Base class for chunk-level events. */
public class ChunkEvent extends Event {

    private final ChunkAccess chunk;

    public ChunkEvent(ChunkAccess chunk) {
        this.chunk = chunk;
    }

    public ChunkAccess getChunk() {
        return chunk;
    }

    public LevelAccessor getLevel() {
        return chunk instanceof LevelChunk levelChunk ? levelChunk.getLevel() : null;
    }

    public static class Load extends ChunkEvent {
        private final LevelChunk levelChunk;

        public Load(LevelChunk chunk) {
            super(chunk);
            this.levelChunk = chunk;
        }

        @Override
        public LevelChunk getChunk() {
            return levelChunk;
        }
    }

    public static class Unload extends ChunkEvent {
        public Unload(LevelChunk chunk) {
            super(chunk);
        }
    }
}
