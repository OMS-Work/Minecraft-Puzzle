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
