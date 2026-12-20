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
