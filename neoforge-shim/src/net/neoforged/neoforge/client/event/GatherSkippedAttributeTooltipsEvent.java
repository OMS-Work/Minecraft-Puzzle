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
