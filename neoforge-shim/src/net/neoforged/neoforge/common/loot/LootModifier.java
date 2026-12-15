/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
