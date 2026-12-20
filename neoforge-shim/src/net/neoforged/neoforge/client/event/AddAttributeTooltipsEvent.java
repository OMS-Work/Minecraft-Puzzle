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
package net.neoforged.neoforge.client.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;

/** Fired while an item's attribute tooltip is being assembled. */
public class AddAttributeTooltipsEvent extends Event {

    private final ItemStack stack;
    private final AttributeTooltipContext context;
    private final List<Component> tooltipLines = new ArrayList<>();

    public AddAttributeTooltipsEvent(ItemStack stack, AttributeTooltipContext context) {
        this.stack = stack;
        this.context = context;
    }

    public ItemStack getStack() {
        return stack;
    }

    public AttributeTooltipContext getContext() {
        return context;
    }

    public void addTooltipLines(Component... lines) {
        if (lines == null) {
            return;
        }
        for (Component line : lines) {
            if (line != null) {
                tooltipLines.add(line);
            }
        }
    }

    public List<Component> getTooltipLines() {
        return tooltipLines;
    }
}
