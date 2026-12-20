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
