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
