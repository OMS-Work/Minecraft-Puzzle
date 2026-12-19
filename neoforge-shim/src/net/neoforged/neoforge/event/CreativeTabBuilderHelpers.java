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
