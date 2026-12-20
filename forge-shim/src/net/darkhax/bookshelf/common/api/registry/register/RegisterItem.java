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

import java.util.function.BiConsumer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Puzzle fallback for the Bookshelf {@code RegisterItem} record.
 */
public record RegisterItem(String owner, BiConsumer<ResourceLocation, Item> registerFunc) {

    public void addBlock(net.minecraft.world.level.block.Block block) {
    }

    public void add(String id) {
    }

    public void add(String id, Item.Properties properties) {
    }

    public void add(String id, Item item) {
    }

    public void add(ResourceLocation id) {
    }

    public void add(ResourceLocation id, Item.Properties properties) {
    }

    public void add(ResourceLocation id, Item item) {
    }
}
