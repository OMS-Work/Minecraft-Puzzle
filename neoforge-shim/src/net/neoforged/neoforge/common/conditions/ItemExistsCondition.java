/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class ItemExistsCondition implements ICondition {
    private final ResourceLocation item;

    public ItemExistsCondition(ResourceLocation item) {
        this.item = item;
    }

    @Override
    public boolean test(IContext context) {
        return item != null && BuiltInRegistries.ITEM.containsKey(item);
    }
}
