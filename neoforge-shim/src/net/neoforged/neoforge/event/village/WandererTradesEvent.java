/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
