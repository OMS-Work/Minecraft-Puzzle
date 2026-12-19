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
