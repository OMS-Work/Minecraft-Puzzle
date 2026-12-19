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
package dev.puzzle.platform.forge.family.network;

import java.util.Objects;

/**
 * 处理器回调上下文（中性描述，重构方案 §3.5）。
 *
 * @param direction 消息到达时的方向（loopback 派发时记录发送方向）
 * @param side 本端点的逻辑侧别；legacy loopback 通道为 {@code null}
 * @param origin 派发来源标识；同 JVM loopback 为 {@code "loopback"}，套接字传输为 {@code "socket"}
 * @param handled 处理器是否已标记处理（对应 Forge {@code setPacketHandled} 语义）
 */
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
