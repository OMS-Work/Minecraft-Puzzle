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
