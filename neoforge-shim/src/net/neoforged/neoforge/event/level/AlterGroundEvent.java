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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.neoforged.bus.api.Event;

/** Fired when a feature alters the ground; replaces the state provider. */
public class AlterGroundEvent extends Event {

    private final TreeDecorator.Context context;
    private StateProvider stateProvider;

    public AlterGroundEvent(TreeDecorator.Context context) {
        this.context = context;
    }

    public TreeDecorator.Context getContext() {
        return context;
    }

    public StateProvider getStateProvider() {
        return stateProvider;
    }

    public void setStateProvider(StateProvider stateProvider) {
        this.stateProvider = stateProvider;
    }

    public interface StateProvider {
        BlockState getState(RandomSource random, BlockPos pos);
    }
}
