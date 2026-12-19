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
 * Type token identifying a registered {@link Capability}. The token is an opaque identity handle;
 * capability instances are resolved by token through the {@code ICapabilityProvider} rather than by
 * class equality.
 *
 * @param <T> capability instance type
 */
public final class CapabilityToken<T> {

    private final Class<T> type;

    CapabilityToken(Class<T> type) {
        this.type = Objects.requireNonNull(type, "type");
    }

    /** The instance type this token stands for. */
    public Class<T> type() {
        return type;
    }

    @Override
    public String toString() {
        return "CapabilityToken[" + type.getName() + "]";
    }
}
