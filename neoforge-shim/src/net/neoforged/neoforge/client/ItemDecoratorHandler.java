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
package net.neoforged.neoforge.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/** Holds the registered item decorators for one stack and renders them. */
public final class ItemDecoratorHandler {

    private static final ItemDecoratorHandler EMPTY = new ItemDecoratorHandler(List.of());
    private static final Map<ItemLike, ItemDecoratorHandler> CACHE = new IdentityHashMap<>();

    private final List<IItemDecorator> decorators;

    private ItemDecoratorHandler(List<IItemDecorator> decorators) {
        this.decorators = decorators;
    }

    public static ItemDecoratorHandler of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return EMPTY;
        }
        ItemLike item = stack.getItem();
        ItemDecoratorHandler handler = CACHE.get(item);
        if (handler == null) {
            List<IItemDecorator> list = new ArrayList<>();
            for (RegisterItemDecorationsEvent.Registration reg
                    : RegisterItemDecorationsEvent.getRegistrations().getOrDefault(item, List.of())) {
                list.add(reg.decorator());
            }
            handler = list.isEmpty() ? EMPTY : new ItemDecoratorHandler(List.copyOf(list));
            CACHE.put(item, handler);
        }
        return handler;
    }

    public void render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        for (IItemDecorator decorator : decorators) {
            decorator.render(guiGraphics, font, stack, xOffset, yOffset);
        }
    }

    public static void clearCache() {
        CACHE.clear();
    }
}
