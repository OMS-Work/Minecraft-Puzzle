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
package net.neoforged.neoforge.event.village;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.bus.api.Event;

/** Fired to add trades to a villager profession. */
public class VillagerTradesEvent extends Event {
    private final VillagerProfession type;
    private final Int2ObjectMap<List<VillagerTrades.ItemListing>> trades;

    public VillagerTradesEvent(VillagerProfession type, Int2ObjectMap<List<VillagerTrades.ItemListing>> trades) {
        this.type = type;
        this.trades = trades;
    }
    public VillagerProfession getType() { return type; }
    public Int2ObjectMap<List<VillagerTrades.ItemListing>> getTrades() { return trades; }
    public void addTrade(int level, VillagerTrades.ItemListing... trades) {
    }
}
