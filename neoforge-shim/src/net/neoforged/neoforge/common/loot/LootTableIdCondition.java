/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;

/** Loot condition matching a loot table id. */
public class LootTableIdCondition implements net.minecraft.world.level.storage.loot.predicates.LootItemCondition {

    private final net.minecraft.resources.ResourceLocation lootTableId;

    public LootTableIdCondition(net.minecraft.resources.ResourceLocation lootTableId) {
        this.lootTableId = lootTableId;
    }

    @Override
    public net.minecraft.world.level.storage.loot.predicates.LootItemConditionType getType() {
        return null;
    }

    @Override
    public boolean test(net.minecraft.world.level.storage.loot.LootContext context) {
        return false;
    }

    public static class Builder {
        public Builder(net.minecraft.resources.ResourceLocation id) {
        }

        public LootTableIdCondition build() {
            return new LootTableIdCondition(null);
        }
    }
}
