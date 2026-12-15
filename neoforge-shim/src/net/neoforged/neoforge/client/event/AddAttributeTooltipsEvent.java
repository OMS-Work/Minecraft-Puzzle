/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
