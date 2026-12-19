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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.Event;

/** Chunk save/load/unload events. */
public class ChunkDataEvent extends Event {

    private final LevelChunk chunk;

    public ChunkDataEvent(LevelChunk chunk) {
        this.chunk = chunk;
    }

    public LevelChunk getChunk() {
        return chunk;
    }

    /** Fired after chunk data was read from disk. */
    public static class Load extends ChunkDataEvent {
        private final CompoundTag data;

        public Load(LevelChunk chunk, CompoundTag data) {
            super(chunk);
            this.data = data;
        }

        public CompoundTag getData() {
            return data;
        }
    }

    /** Fired before chunk data is written to disk. */
    public static class Save extends ChunkDataEvent {
        private final CompoundTag data;

        public Save(LevelChunk chunk, CompoundTag data) {
            super(chunk);
            this.data = data;
        }

        public CompoundTag getData() {
            return data;
        }
    }

    /** Fired when a chunk leaves memory. */
    public static class Unload extends ChunkDataEvent {
        public Unload(LevelChunk chunk) {
            super(chunk);
        }
    }
}
