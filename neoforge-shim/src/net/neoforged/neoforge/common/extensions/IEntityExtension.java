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
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.capabilities.EntityCapability;

import javax.annotation.Nullable;

/** NeoForge counterpart: entity capability queries. Grafted onto vanilla Entity by {@code CapabilityExtensionCompat}; default methods resolve against the registered providers. */
public interface IEntityExtension {

    default Entity getSelf() {
        return (Entity) (Object) this;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(EntityCapability<T, C> capability, @Nullable C context) {
        return capability.getCapability(getSelf(), context);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(EntityCapability<T, C> capability) {
        return getCapability(capability, null);
    }

    default boolean isAddedToLevel() {
        return getSelf().level() != null && !getSelf().isRemoved();
    }

    default void onAddedToLevel() {
    }

    default void onRemovedFromLevel() {
    }
}
