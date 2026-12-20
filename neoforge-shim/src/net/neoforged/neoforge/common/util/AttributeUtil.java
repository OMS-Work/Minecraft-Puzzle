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
package net.neoforged.neoforge.common.util;

import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Helpers to format attribute modifiers on item tooltips. */
public final class AttributeUtil {

    private static Method modifierTooltip;

    private AttributeUtil() {
    }

    public static Multimap<Holder<Attribute>, AttributeModifier> sortedMap() {
        Map<Holder<Attribute>, Collection<AttributeModifier>> map =
                new TreeMap<>(Comparator.comparing(AttributeUtil::sortKey));
        return Multimaps.newMultimap(map, ArrayList::new);
    }

    private static String sortKey(Holder<Attribute> holder) {
        if (holder == null) {
            return "";
        }
        return holder.unwrapKey().map(key -> key.location().toString()).orElse("");
    }

    public static void applyTextFor(ItemStack stack, Consumer<Component> tooltipAdder,
            Multimap<Holder<Attribute>, AttributeModifier> attributes, AttributeTooltipContext context) {
        if (stack == null || tooltipAdder == null || attributes == null || attributes.isEmpty()) {
            return;
        }
        Player player = context == null ? null : context.player();
        try {
            if (modifierTooltip == null) {
                Method method = ItemStack.class.getDeclaredMethod("addModifierTooltip", Consumer.class,
                        Player.class, Holder.class, AttributeModifier.class);
                method.setAccessible(true);
                modifierTooltip = method;
            }
            for (Map.Entry<Holder<Attribute>, AttributeModifier> entry : attributes.entries()) {
                try {
                    modifierTooltip.invoke(stack, tooltipAdder, player, entry.getKey(), entry.getValue());
                } catch (Throwable ignored) {
                    // A single malformed modifier must not hide the remaining lines.
                }
            }
        } catch (Throwable ignored) {
            // Attribute tooltip formatting is best-effort.
        }
    }
}
