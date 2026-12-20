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
package net.darkhax.bookshelf.common.api.registry.register;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.common.collect.Multimap;
import com.google.common.collect.MultimapBuilder;

import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;

import net.darkhax.bookshelf.common.api.entity.villager.MerchantTier;

/**
 * Puzzle fallback for the Bookshelf villager-trade registrar.
 */
public class RegisterVillagerTrades {

    private final Map<VillagerProfession, Multimap<Integer, VillagerTrades.ItemListing>> villagerTrades =
            new HashMap<>();
    private final List<VillagerTrades.ItemListing> rareTrades = new ArrayList<>();
    private final List<VillagerTrades.ItemListing> commonTrades = new ArrayList<>();

    public RegisterVillagerTrades() {
    }

    public void addTrade(VillagerProfession profession, int tier, VillagerTrades.ItemListing listing) {
    }

    public void addTrade(VillagerProfession profession, MerchantTier tier, VillagerTrades.ItemListing listing) {
    }

    public void addWanderingTrade(VillagerTrades.ItemListing listing, boolean rare) {
    }

    public void addRareWanderingTrade(VillagerTrades.ItemListing listing) {
    }

    public void addCommonWanderingTrade(VillagerTrades.ItemListing listing) {
    }

    public Map<VillagerProfession, Multimap<Integer, VillagerTrades.ItemListing>> getVillagerTrades() {
        return this.villagerTrades;
    }

    public List<VillagerTrades.ItemListing> getRareWanderingTrades() {
        return this.rareTrades;
    }

    public List<VillagerTrades.ItemListing> getCommonWanderingTrades() {
        return this.commonTrades;
    }

    private static Multimap<Integer, VillagerTrades.ItemListing> newMultimap() {
        return MultimapBuilder.hashKeys().arrayListValues().build();
    }
}
