/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.bridge;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Runtime side of CuriosCompat: Curios' own SlotAttribute helper is only reachable reflectively. */
public final class CuriosBridge {

    private CuriosBridge() {
    }

    @SuppressWarnings("unchecked")
    public static ItemAttributeModifiers withSlotModifier(ItemAttributeModifiers modifiers, String slot,
                                                          ResourceLocation id, double amount,
                                                          AttributeModifier.Operation operation,
                                                          EquipmentSlotGroup group) {
        try {
            Class<?> slotAttribute = Class.forName("top.theillusivec4.curios.api.SlotAttribute");
            Object holder = slotAttribute.getMethod("getOrCreate", String.class).invoke(null, slot);
            if (modifiers == null) {
                modifiers = ItemAttributeModifiers.EMPTY;
            }
            return modifiers.withModifierAdded((Holder<Attribute>) holder,
                    new AttributeModifier(id, amount, operation), group);
        } catch (Throwable failure) {
            return modifiers == null ? ItemAttributeModifiers.EMPTY : modifiers;
        }
    }
}
