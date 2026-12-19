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
