/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
