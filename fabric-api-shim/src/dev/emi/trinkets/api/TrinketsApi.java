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
