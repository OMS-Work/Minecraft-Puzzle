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
