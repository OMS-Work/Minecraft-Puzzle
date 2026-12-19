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
