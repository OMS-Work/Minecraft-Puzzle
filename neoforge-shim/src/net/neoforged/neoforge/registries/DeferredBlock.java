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
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;

/** Block-specific deferred holder, matching NeoForge's type shape. */
public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T>
        implements net.minecraft.world.level.ItemLike {

    public DeferredBlock(ResourceKey<Block> key) {
        super(key);
    }

    @Override
    public net.minecraft.world.item.Item asItem() {
        Block block = get();
        return block == null ? net.minecraft.world.item.Items.AIR : block.asItem();
    }
}
