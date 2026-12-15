/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.emi.trinkets.api;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * Minimal Trinkets facade. Mods that only require the API at class-load time can initialise against
 * it; entities report no equipped trinkets, so accessory behaviour degrades to "nothing equipped"
 * instead of aborting mod initialisation.
 */
public final class TrinketsApi {
    private static final Map<Item, Trinket> REGISTERED = new ConcurrentHashMap<>();

    private TrinketsApi() {
    }

    public static void registerTrinket(Item item, Trinket trinket) {
        REGISTERED.put(item, trinket);
    }

    public static void registerTrinket(ResourceLocation id, Trinket trinket) {
        // id-based registration carries no Item yet; ignored until a stack is resolved
    }

    public static Optional<Trinket> getTrinket(Item item) {
        return Optional.ofNullable(REGISTERED.get(item));
    }

    public static Optional<TrinketComponent> getTrinketComponent(LivingEntity entity) {
        return Optional.empty();
    }

    public static TrinketEnums.DropRule getDropRule(net.minecraft.world.item.ItemStack stack) {
        return TrinketEnums.DropRule.DEFAULT;
    }
}
