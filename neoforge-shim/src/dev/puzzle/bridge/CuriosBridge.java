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
