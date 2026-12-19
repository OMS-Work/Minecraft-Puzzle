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
