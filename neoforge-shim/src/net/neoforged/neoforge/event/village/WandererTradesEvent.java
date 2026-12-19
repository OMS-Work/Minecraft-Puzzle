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

import java.util.List;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.bus.api.Event;

/** Fired to add trades to the wandering trader. */
public class WandererTradesEvent extends Event {
    private final List<VillagerTrades.ItemListing> genericTrades;
    private final List<VillagerTrades.ItemListing> rareTrades;

    public WandererTradesEvent(List<VillagerTrades.ItemListing> genericTrades, List<VillagerTrades.ItemListing> rareTrades) {
        this.genericTrades = genericTrades;
        this.rareTrades = rareTrades;
    }
    public List<VillagerTrades.ItemListing> getGenericTrades() { return genericTrades; }
    public List<VillagerTrades.ItemListing> getRareTrades() { return rareTrades; }
    public void addGenericTrade(VillagerTrades.ItemListing trade) { genericTrades.add(trade); }
    public void addRareTrade(VillagerTrades.ItemListing trade) { rareTrades.add(trade); }
}
