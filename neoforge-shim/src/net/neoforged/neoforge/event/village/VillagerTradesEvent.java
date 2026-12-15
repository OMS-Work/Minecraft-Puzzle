/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
