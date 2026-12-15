/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import java.util.Collection;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Helpers for NeoForge members injected into {@code CreativeModeTab.Builder}. */
public final class CreativeTabBuilderHelpers {

    private CreativeTabBuilderHelpers() {
    }

    public static CreativeModeTab.Builder displayItems(CreativeModeTab.Builder builder, Collection<?> items) {
        return builder.displayItems((parameters, output) -> {
            for (Object entry : items) {
                if (entry instanceof ItemStack stack) {
                    if (!stack.isEmpty()) {
                        output.accept(stack);
                    }
                } else if (entry instanceof ItemLike like) {
                    output.accept(like);
                }
            }
        });
    }
}
