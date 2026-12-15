/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
