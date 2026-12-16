/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.world.poi;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Set;
import java.util.function.BiConsumer;

/** NeoForge event allowing mods to attach extra block states to a point-of-interest type. */
public final class ExtendPoiTypesEvent extends Event implements IModBusEvent {

    private final BiConsumer<ResourceKey<PoiType>, Set<BlockState>> registrar;

    public ExtendPoiTypesEvent(BiConsumer<ResourceKey<PoiType>, Set<BlockState>> registrar) {
        this.registrar = registrar;
    }

    public void addBlockToPoi(ResourceKey<PoiType> typeKey, Block block) {
        if (block == null) {
            return;
        }
        addStatesToPoi(typeKey, Set.copyOf(block.getStateDefinition().getPossibleStates()));
    }

    /** Legacy overload kept for mods built against older shims; maxTickets is not restrictable here. */
    public void addBlockToPoi(ResourceKey<PoiType> typeKey, Block block, int maxTickets) {
        addBlockToPoi(typeKey, block);
    }

    public void addStatesToPoi(ResourceKey<PoiType> typeKey, Set<BlockState> states) {
        if (typeKey == null || states == null || states.isEmpty()) {
            return;
        }
        registrar.accept(typeKey, states);
    }
}