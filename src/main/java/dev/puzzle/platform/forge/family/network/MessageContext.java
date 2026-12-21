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
package dev.puzzle.platform.forge.family.network;

import java.util.Objects;

/** 处理器回调上下文（中性描述，重构方案 §3.5）。 */
public record MessageContext(NetworkDirection direction, LogicalSide side, String origin, boolean handled) {

    public MessageContext {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(origin, "origin");
    }

    /** Convenience constructor for an unhandled context without a side. */
    public MessageContext(NetworkDirection direction, String origin) {
        this(direction, null, origin, false);
    }

    /** Return a copy with the handled flag set to {@code value}. */
    public MessageContext withHandled(boolean value) {
        return new MessageContext(direction, side, origin, value);
    }
}
