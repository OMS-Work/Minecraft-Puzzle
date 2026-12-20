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
package net.neoforged.neoforge.common.loot;

/** Marker for global loot modifiers. */
public interface IGlobalLootModifier {

    /** Placeholder dispatch codec; mods only read this field during class initialisation. */
    com.mojang.serialization.MapCodec<IGlobalLootModifier> CODEC =
            com.mojang.serialization.MapCodec.unit(() -> (IGlobalLootModifier) null);

    /** Conditions codec used by mods' static serialisers. */
    com.mojang.serialization.Codec<net.minecraft.world.level.storage.loot.predicates.LootItemCondition[]>
            LOOT_CONDITIONS_CODEC = net.minecraft.world.level.storage.loot.predicates.LootItemCondition.DIRECT_CODEC
                    .listOf()
                    .xmap(list -> list.toArray(new net.minecraft.world.level.storage.loot.predicates.LootItemCondition[0]),
                            java.util.Arrays::asList);
}
