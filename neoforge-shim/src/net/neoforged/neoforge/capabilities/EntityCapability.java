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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/** Entity capability token. */
public class EntityCapability<T, C> extends BaseCapability<T, C> {

    public EntityCapability() {
        super(null, null, null);
    }

    public EntityCapability(ResourceLocation id, Class<T> type, Class<C> contextType) {
        super(id, type, contextType);
    }

    public static EntityCapability<Object, Void> createVoid(ResourceLocation id, Class<?> type) {
        return new EntityCapability<>(id, (Class<Object>) type, Void.class);
    }

    private static final Map<EntityCapability<?, ?>, Map<EntityType<?>, ICapabilityProvider<?, ?, ?>>>
            PROVIDERS = new IdentityHashMap<>();

    public static <T, C> void registerProvider(EntityCapability<T, C> capability, EntityType<?> type,
                                               ICapabilityProvider<T, C, ?> provider) {
        PROVIDERS.computeIfAbsent(capability, key -> new IdentityHashMap<>()).put(type, provider);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public T getCapability(Entity entity, C context) {
        if (entity == null) {
            return null;
        }
        Map<EntityType<?>, ICapabilityProvider<?, ?, ?>> byType = PROVIDERS.get(this);
        if (byType == null) {
            return null;
        }
        ICapabilityProvider<?, ?, ?> provider = byType.get(entity.getType());
        if (provider == null) {
            return null;
        }
        try {
            return (T) ((ICapabilityProvider) provider).getCapability(entity, context);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    public T getCapability(Entity entity) {
        return getCapability(entity, null);
    }

    public boolean isRegistered(EntityType<?> type) {
        Map<EntityType<?>, ICapabilityProvider<?, ?, ?>> byType = PROVIDERS.get(this);
        return byType != null && byType.containsKey(type);
    }
}
