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
package net.minecraftforge.network.simple;

import net.minecraft.network.protocol.PacketFlow;

import java.util.function.Consumer;

/** Forge 1.21.1 BaseProtocol（协议阶段 ↔ 方向流的泛型基类形状）。 */
public interface BaseProtocol<FLOW, PROTOCOL extends BaseProtocol<FLOW, PROTOCOL>> {

    /** Obtain the flow for the given packet direction. */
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
