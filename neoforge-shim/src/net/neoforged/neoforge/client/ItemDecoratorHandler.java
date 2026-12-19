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
