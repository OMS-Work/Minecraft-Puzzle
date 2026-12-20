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
