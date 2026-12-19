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
