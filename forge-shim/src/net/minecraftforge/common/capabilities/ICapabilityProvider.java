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
