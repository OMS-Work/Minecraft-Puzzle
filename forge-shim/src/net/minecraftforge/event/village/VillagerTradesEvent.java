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
package net.minecraftforge.event.village;

import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Fired once per registered villager profession so mods can contribute trades. */
@Cancelable
public class VillagerTradesEvent extends Event {

    protected final Int2ObjectMap<List<VillagerTrades.ItemListing>> trades;
    protected final VillagerProfession type;

    public VillagerTradesEvent(Int2ObjectMap<List<VillagerTrades.ItemListing>> trades,
                               VillagerProfession type) {
        this.trades = trades;
        this.type = type;
    }

    /** The trade lists by villager level for this profession. */
    public Int2ObjectMap<List<VillagerTrades.ItemListing>> getTrades() {
        return trades;
    }

    /** The profession whose trades are being gathered. */
    public VillagerProfession getType() {
        return type;
    }
}
