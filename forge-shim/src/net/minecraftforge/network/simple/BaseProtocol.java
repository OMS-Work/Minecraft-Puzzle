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
package net.minecraftforge.network.simple;

import net.minecraft.network.protocol.PacketFlow;

import java.util.function.Consumer;

/**
 * Forge 1.21.1 {@code BaseProtocol}（协议阶段 ↔ 方向流的泛型基类形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.simple.BaseProtocol}：{@code FLOW} 为方向流
 * 类型变量，{@code PROTOCOL} 为回链协议类型。方向便捷入口（{@link #clientbound()} /
 * {@link #serverbound()} / {@link #bidirectional()}）在字节码层擦除为 {@code Object} 返回，
 * 与上游引用件一致——模组调用点按 {@code Object} 接收再 checkcast 到具体流类型。</p>
 *
 * @param <FLOW>     flow type produced for a direction
 * @param <PROTOCOL> protocol type returned by the consumer variants
 */
public interface BaseProtocol<FLOW, PROTOCOL extends BaseProtocol<FLOW, PROTOCOL>> {

    /**
     * Obtain the flow for the given packet direction.
     *
     * @param direction packet flow; {@code null} means bidirectional
     * @return the flow handle (erased to {@link Object} in the bytecode signature)
     */
    FLOW flow(PacketFlow direction);

    /** Configure the flow for the given direction with the consumer. */
    PROTOCOL flow(PacketFlow direction, Consumer<FLOW> consumer);

    /** Client-bound flow (server -> client). */
    default FLOW clientbound() {
        return flow(PacketFlow.CLIENTBOUND);
    }

    /** Configure the client-bound flow with the given consumer. */
    default PROTOCOL clientbound(Consumer<FLOW> consumer) {
        return flow(PacketFlow.CLIENTBOUND, consumer);
    }

    /** Server-bound flow (client -> server). */
    default FLOW serverbound() {
        return flow(PacketFlow.SERVERBOUND);
    }

    /** Configure the server-bound flow with the given consumer. */
    default PROTOCOL serverbound(Consumer<FLOW> consumer) {
        return flow(PacketFlow.SERVERBOUND, consumer);
    }

    /** Bidirectional flow. */
    default FLOW bidirectional() {
        return flow(null);
    }

    /** Configure the bidirectional flow with the given consumer. */
    default PROTOCOL bidirectional(Consumer<FLOW> consumer) {
        return flow(null, consumer);
    }
}
