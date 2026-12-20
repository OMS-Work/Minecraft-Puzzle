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
package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Fabric API block break callbacks (1.20 era). Fired by Puzzle's block break hook when present. */
public final class PlayerBlockBreakEvents {

    private PlayerBlockBreakEvents() {
    }

    @FunctionalInterface
    public interface Before {

        boolean beforeBlockBreak(Level world, Player player, BlockPos pos, BlockState state,
                                 BlockEntity blockEntity);
    }

    @FunctionalInterface
    public interface After {

        void afterBlockBreak(Level world, Player player, BlockPos pos, BlockState state,
                             BlockEntity blockEntity);
    }

    public static final Event<Before> BEFORE = EventFactory.createArrayBacked(Before.class,
            listeners -> (world, player, pos, state, entity) -> {
                for (Before listener : listeners) {
                    if (!listener.beforeBlockBreak(world, player, pos, state, entity)) {
                        return false;
                    }
                }
                return true;
            });

    @FunctionalInterface
    public interface Canceled {

        void onBlockBreakCanceled(Level world, Player player, BlockPos pos, BlockState state,
                                  BlockEntity blockEntity);
    }

    public static final Event<Canceled> CANCELED = EventFactory.createArrayBacked(Canceled.class,
            listeners -> (world, player, pos, state, entity) -> {
                for (Canceled listener : listeners) {
                    listener.onBlockBreakCanceled(world, player, pos, state, entity);
                }
            });

    public static final Event<After> AFTER = EventFactory.createArrayBacked(After.class,
            listeners -> (world, player, pos, state, entity) -> {
                for (After listener : listeners) {
                    listener.afterBlockBreak(world, player, pos, state, entity);
                }
            });
}
