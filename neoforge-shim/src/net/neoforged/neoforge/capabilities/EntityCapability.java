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
