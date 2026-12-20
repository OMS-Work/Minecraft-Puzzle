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

import java.util.Map;
import java.util.function.BiConsumer;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.DecoratedPotPattern;

/**
 * Puzzle fallback for the Bookshelf decorated-pot pattern registrar record.
 */
public record RegisterPotPatterns(
        String owner,
        Map<Item, ResourceKey<DecoratedPotPattern>> itemMap,
        BiConsumer<ResourceLocation, ResourceKey<DecoratedPotPattern>> registerFunc) {

    public ResourceKey<DecoratedPotPattern> add(String id) {
        return null;
    }

    public ResourceKey<DecoratedPotPattern> add(ResourceLocation id) {
        return null;
    }

    public void add(Item item, String id) {
    }

    public void add(Item item, ResourceLocation id) {
    }
}
