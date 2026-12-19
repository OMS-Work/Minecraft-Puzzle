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
