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
