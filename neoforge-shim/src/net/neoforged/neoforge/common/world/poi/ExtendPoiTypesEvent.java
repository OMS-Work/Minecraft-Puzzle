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
