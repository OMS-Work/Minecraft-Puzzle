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
