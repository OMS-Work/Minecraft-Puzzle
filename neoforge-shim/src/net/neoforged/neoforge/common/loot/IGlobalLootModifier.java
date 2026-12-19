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
