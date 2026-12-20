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
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Puzzle fallback for the Bookshelf item-tab registrar record.
 */
public record RegisterItemTab(
        String owner, BiConsumer<ResourceLocation, CreativeModeTab> registerFunc) {

    public void add(String id, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator generator) {
    }

    public void add(String id, Supplier<ItemStack> icon) {
    }

    public void add(String id, Consumer<CreativeModeTab.Builder> configurer) {
    }

    public void add(String id, CreativeModeTab tab) {
    }

    public Component title(String id) {
        return Component.literal(id);
    }
}
