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
