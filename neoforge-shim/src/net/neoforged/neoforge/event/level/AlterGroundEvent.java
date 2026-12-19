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
