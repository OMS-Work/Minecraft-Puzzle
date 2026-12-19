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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry of registered {@link Capability} tokens (Forge 1.21.1 {@code CapabilityManager} shape).
 *
 * <p>Registration happens through the mod-bus {@link RegisterCapabilitiesEvent} before
 * {@code FMLCommonSetupEvent}; this manager keeps name → capability and token → capability indexes
 * and exposes the provider resolution helper used by attached objects. The backing store for the
 * attached instances themselves is the family {@code AttachmentService}; this registry only holds
 * the capability descriptors.</p>
 *
 * <p>Thread-safe: every index read/write goes through the internal lock; {@link #registered()}
 * returns an immutable snapshot.</p>
 */
public final class CapabilityManager {

    private static final Map<String, Capability<?>> BY_NAME = new LinkedHashMap<>();
    private static final Map<CapabilityToken<?>, Capability<?>> BY_TOKEN = new LinkedHashMap<>();
    private static final Object LOCK = new Object();

    private CapabilityManager() {
    }

    /**
     * Register a capability without a held default instance.
     *
     * @param type     capability instance type
     * @param name     capability name (non-blank, conventionally {@code modid:capability})
     * @param provider provider supplying instances on demand
     * @return the registered capability handle
     */
    public static <T> Capability<T> register(Class<T> type, String name, ICapabilityProvider provider) {
        return register(type, name, null, provider);
    }

    /**
     * Register a capability with an optional default instance.
     *
     * @param type           capability instance type
     * @param name           capability name (non-blank)
     * @param defaultInstance optional held instance; may be {@code null}
     * @param provider       provider supplying instances on demand
     * @return the registered capability handle
     */
    public static <T> Capability<T> register(Class<T> type, String name, T defaultInstance,
                                             ICapabilityProvider provider) {
        Objects.requireNonNull(type, "type");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("capability name must not be blank");
        }
        Objects.requireNonNull(provider, "provider");
        synchronized (LOCK) {
            Capability<T> capability = new Capability<>(name, type, defaultInstance, provider);
            BY_NAME.put(name, capability);
            BY_TOKEN.put(capability.token(), capability);
            return capability;
        }
    }

    /** Look up a registered capability by name. */
    public static Optional<Capability<?>> byName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        synchronized (LOCK) {
            return Optional.ofNullable(BY_NAME.get(name));
        }
    }

    /** Look up a registered capability by its token identity. */
    public static Optional<Capability<?>> byToken(CapabilityToken<?> token) {
        if (token == null) {
            return Optional.empty();
        }
        synchronized (LOCK) {
            return Optional.ofNullable(BY_TOKEN.get(token));
        }
    }

    /** Immutable snapshot of every registered capability, registration order. */
    public static Collection<Capability<?>> registered() {
        synchronized (LOCK) {
            return List.copyOf(BY_NAME.values());
        }
    }

    /**
     * Resolve {@code capability} from {@code provider} for the given side. Returns an empty
     * {@link LazyOptional} when the provider is absent or yields no instance.
     */
    public static <T> LazyOptional<T> resolve(ICapabilityProvider provider, Capability<T> capability,
                                            Direction side) {
        if (provider == null || capability == null) {
            return LazyOptional.empty();
        }
        LazyOptional<T> resolved = provider.getCapability(capability, side);
        return resolved == null ? LazyOptional.empty() : resolved;
    }
}
