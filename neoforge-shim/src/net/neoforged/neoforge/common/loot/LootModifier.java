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
