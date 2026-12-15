/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
