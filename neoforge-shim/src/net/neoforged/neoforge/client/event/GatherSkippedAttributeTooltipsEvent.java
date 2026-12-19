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
package net.neoforged.neoforge.client.event;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;

/** Client event to gather attribute tooltips that should be skipped. */
public class GatherSkippedAttributeTooltipsEvent extends Event {

    private final ItemStack stack;
    private final AttributeTooltipContext context;
    private boolean skippingAll;
    private final Set<ResourceLocation> skippedIds = new HashSet<>();
    private final Set<EquipmentSlotGroup> skippedGroups = new HashSet<>();

    public GatherSkippedAttributeTooltipsEvent(ItemStack stack, AttributeTooltipContext context) {
        this.stack = stack;
        this.context = context;
    }

    public ItemStack getStack() {
        return stack;
    }

    public AttributeTooltipContext getContext() {
        return context;
    }

    public boolean isSkippingAll() {
        return skippingAll;
    }

    public void skipId(ResourceLocation id) {
        if (id != null) {
            skippedIds.add(id);
        }
    }

    public void skipGroup(EquipmentSlotGroup group) {
        if (group != null) {
            skippedGroups.add(group);
        }
    }

    public void setSkipAll(boolean skipAll) {
        this.skippingAll = skipAll;
    }

    public boolean isSkipped(ResourceLocation id) {
        return skippingAll || (id != null && skippedIds.contains(id));
    }

    public boolean isSkipped(EquipmentSlotGroup group) {
        return skippingAll || (group != null && skippedGroups.contains(group));
    }

    public boolean isSkipped(EquipmentSlot slot) {
        if (skippingAll || slot == null) {
            return skippingAll;
        }
        for (EquipmentSlotGroup group : skippedGroups) {
            if (group.test(slot)) {
                return true;
            }
        }
        return false;
    }
}
