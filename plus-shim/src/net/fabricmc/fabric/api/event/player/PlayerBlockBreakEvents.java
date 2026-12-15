/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
