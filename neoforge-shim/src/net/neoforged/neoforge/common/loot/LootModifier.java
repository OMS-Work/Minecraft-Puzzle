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

import com.mojang.datafixers.Products;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Minimal base class for NeoForge global loot modifiers. */
public abstract class LootModifier implements IGlobalLootModifier {

    protected final ILootCondition[] conditions;

    protected LootModifier(ILootCondition[] conditions) {
        this.conditions = conditions;
    }

    public ILootCondition[] getConditions() {
        return conditions;
    }

    /** NeoForge 1.21.1 helper used by mods' static CODEC initialisers. */
    public static <T extends LootModifier> Products.P1<RecordCodecBuilder.Mu<T>, LootItemCondition[]> codecStart(
            RecordCodecBuilder.Instance<T> instance) {
        return instance.group(
                LootItemCondition.DIRECT_CODEC.listOf()
                        .xmap(list -> list.toArray(LootItemCondition[]::new), java.util.Arrays::asList)
                        .fieldOf("conditions")
                        .forGetter(mod -> (LootItemCondition[]) mod.conditions));
    }
}
