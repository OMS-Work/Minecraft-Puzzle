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
package net.neoforged.neoforge.registries.datamaps.builtin;

import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/** Built-in data map types. */
public final class NeoForgeDataMaps {

    public static final DataMapType<Block, ?> OXIDIZABLES = new DataMapType<>();
    public static final DataMapType<Block, ?> WAXABLES = new DataMapType<>();
    public static final DataMapType<Block, ?> STRIPPABLES = new DataMapType<>();
    public static final DataMapType<net.minecraft.world.level.ItemLike, ?> FURNACE_FUELS =
            new DataMapType<>();
    public static final DataMapType<net.minecraft.world.level.ItemLike, ?> COMPOSTABLES =
            new DataMapType<>();
    public static final DataMapType<Block, ?> FLATTENABLES = new DataMapType<>();

    private NeoForgeDataMaps() {
    }
}
