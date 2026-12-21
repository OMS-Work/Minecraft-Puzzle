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

import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Event;

/** Fired to gather the wandering merchant's generic and rare trade lists. */
public class WandererTradesEvent extends Event {

    protected final List<VillagerTrades.ItemListing> generic;
    protected final List<VillagerTrades.ItemListing> rare;

    public WandererTradesEvent(List<VillagerTrades.ItemListing> generic,
                               List<VillagerTrades.ItemListing> rare) {
        this.generic = generic;
        this.rare = rare;
    }

    /** Trades offered from the generic wandering merchant list. */
    public List<VillagerTrades.ItemListing> getGenericTrades() {
        return generic;
    }

    /** Trades offered from the rare wandering merchant list. */
    public List<VillagerTrades.ItemListing> getRareTrades() {
        return rare;
    }
}
