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
