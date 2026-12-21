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
package net.minecraftforge.network.payload.handler;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;

import java.util.function.BiConsumer;

/** Forge 1.21.1 PayloadHandlerFlow（handler 协议单方向载荷登记流形状）。 */
public interface PayloadHandlerFlow<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        extends PayloadHandlerProtocol<BUF, BASE> {

    /** Register a handler packet type on this flow; the inbound payload itself must implement SimplePacket . */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec);

    /** Register a handler packet type marked as main-thread handler (upstream addMain). */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> addMain(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec);

    /** Register a payload type on this flow with an explicit inbound consumer. */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer);

    /** Finish registration and build the channel bound to the registered payloads. */
    Channel<CustomPacketPayload> build();
}
