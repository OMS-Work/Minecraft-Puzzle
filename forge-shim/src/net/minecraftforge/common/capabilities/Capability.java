/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
