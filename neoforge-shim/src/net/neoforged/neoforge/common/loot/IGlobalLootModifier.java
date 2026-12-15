/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
