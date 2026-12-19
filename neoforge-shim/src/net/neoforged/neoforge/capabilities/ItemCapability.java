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
package net.neoforged.neoforge.capabilities;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Item capability token. */
public class ItemCapability<T, C> extends BaseCapability<T, C> {

    public ItemCapability() {
        super(null, null, null);
    }

    public ItemCapability(ResourceLocation id, Class<T> type, Class<C> contextType) {
        super(id, type, contextType);
    }

    public static ItemCapability<Object, Void> createVoid(ResourceLocation id, Class<?> type) {
        return new ItemCapability<>(id, (Class<Object>) type, Void.class);
    }

    public static ItemCapability<Object, Void> create(ResourceLocation id, Class<?> type) {
        return new ItemCapability<>(id, (Class<Object>) type, Void.class);
    }

    private static final Map<ItemCapability<?, ?>, List<ICapabilityProvider<?, ?, ?>>> PROVIDERS =
            new IdentityHashMap<>();

    public static <T, C> void registerProvider(ItemCapability<T, C> capability,
                                               ICapabilityProvider<T, C, ?> provider) {
        PROVIDERS.computeIfAbsent(capability, key -> new ArrayList<>()).add(provider);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public T getCapability(ItemStack stack, C context) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        List<ICapabilityProvider<?, ?, ?>> providers = PROVIDERS.get(this);
        if (providers == null) {
            return null;
        }
        for (ICapabilityProvider<?, ?, ?> provider : providers) {
            try {
                T result = (T) ((ICapabilityProvider) provider).getCapability(stack, context);
                if (result != null) {
                    return result;
                }
            } catch (Throwable ignored) {
                // skip providers that throw on this item
            }
        }
        return null;
    }

    @Nullable
    public T getCapability(ItemStack stack) {
        return getCapability(stack, null);
    }
}
