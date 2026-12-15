/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.LevelAccessor;

/** Fired when a note block is played. */
public class NoteBlockEvent extends BlockEvent {

    public NoteBlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
        super(level, pos, state);
    }

    public static class Play extends NoteBlockEvent {
        private final int vanillaNoteId;
        private final NoteBlockInstrument instrument;

        public Play(LevelAccessor level, BlockPos pos, BlockState state, int vanillaNoteId, NoteBlockInstrument instrument) {
            super(level, pos, state);
            this.vanillaNoteId = vanillaNoteId;
            this.instrument = instrument;
        }

        public int getVanillaNoteId() { return vanillaNoteId; }
        public NoteBlockInstrument getInstrument() { return instrument; }
    }
}
