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
