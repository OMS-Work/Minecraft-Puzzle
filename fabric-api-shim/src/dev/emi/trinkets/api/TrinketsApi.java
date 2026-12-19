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
package dev.emi.trinkets.api;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** Minimal Trinkets facade. */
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
