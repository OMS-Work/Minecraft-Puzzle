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
package net.minecraftforge.common.capabilities;

import net.minecraft.core.Direction;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Contract for an object that supplies {@link Capability} instances (Forge 1.21.1 shape).
 *
 * <p>Providers are attached to objects through {@code AttachCapabilitiesEvent}; on capability
 * lookup the provider resolves the requested token for the given side. The default implementation
 * returns an empty {@link LazyOptional}, preserving source/binary compatibility with the earlier
 * marker-interface stub. Real Forge wraps attached providers in a capability dispatcher; in this
 * lane the attached instances are mirrored onto the family {@code AttachmentService} as the
 * backing store.</p>
 */
public interface ICapabilityProvider {

    /**
     * Resolve the instance for {@code capability} attached to the backing object.
     *
     * @param capability capability token to resolve
     * @param side       capability side (block/fluid context); may be {@code null}
     * @return a present {@link LazyOptional} when supported, otherwise an empty one
     */
    default <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        return LazyOptional.empty();
    }
}
