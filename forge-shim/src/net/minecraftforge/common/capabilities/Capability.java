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

import java.util.Objects;

/**
 * Registered capability handle (Forge 1.21.1 shape). A capability pairs a named type token with the
 * provider that supplies its instances; lookup/equality is by token identity.
 *
 * @param <T> capability instance type
 */
public final class Capability<T> {

    private final String name;
    private final CapabilityToken<T> token;
    private final T defaultInstance;
    private final ICapabilityProvider provider;

    Capability(String name, Class<T> type, T defaultInstance, ICapabilityProvider provider) {
        this.name = Objects.requireNonNull(name, "name");
        this.token = new CapabilityToken<>(Objects.requireNonNull(type, "type"));
        this.defaultInstance = defaultInstance;
        this.provider = provider;
    }

    /** Registered capability name (conventionally {@code modid:capability}). */
    public String name() {
        return name;
    }

    /** Opaque type token for this capability. */
    public CapabilityToken<T> token() {
        return token;
    }

    /** Optional default instance held by the registration; may be {@code null}. */
    public T getInstance() {
        return defaultInstance;
    }

    /** Provider supplying capability instances for attached objects. */
    public ICapabilityProvider provider() {
        return provider;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Capability<?> capability && token == capability.token;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(token);
    }

    @Override
    public String toString() {
        return "Capability[" + name + "]";
    }
}
