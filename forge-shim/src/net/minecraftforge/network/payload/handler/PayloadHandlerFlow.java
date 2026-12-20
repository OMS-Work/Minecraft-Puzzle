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
package net.minecraftforge.network.payload.handler;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;

import java.util.function.BiConsumer;

/**
 * Forge 1.21.1 {@code PayloadHandlerFlow}（handler 协议单方向载荷登记流形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.payload.handler.PayloadHandlerFlow}：
 * 在选定阶段与方向上登记载荷类型与编解码器。无显式 consumer 的登记要求载荷实现
 * {@code SimplePacket<CTX>}，入站由其 {@code handle(CTX, Context)} 回调；带 consumer 的
 * 重载与普通 {@code PayloadFlow.add} 行为一致。{@link #build()} 产出绑定这些载荷的
 * {@link Channel}。</p>
 *
 * @param <BUF>  buffer type carried by the flow
 * @param <BASE> base payload type carried by the flow
 */
public interface PayloadHandlerFlow<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        extends PayloadHandlerProtocol<BUF, BASE> {

    /**
     * Register a handler packet type on this flow; the inbound payload itself must implement
     * {@code SimplePacket<CTX>}.
     *
     * @param type  payload type registry key
     * @param codec stream codec for the payload
     * @param <MSG> concrete payload type
     * @return this flow for chaining further registrations
     */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec);

    /**
     * Register a handler packet type marked as main-thread handler (upstream {@code addMain}).
     *
     * @param type  payload type registry key
     * @param codec stream codec for the payload
     * @param <MSG> concrete payload type
     * @return this flow for chaining further registrations
     */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> addMain(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec);

    /**
     * Register a payload type on this flow with an explicit inbound consumer.
     *
     * @param type     payload type registry key
     * @param codec    stream codec for the payload
     * @param consumer inbound handler invoked with the decoded payload and its context
     * @param <MSG>    concrete payload type
     * @return this flow for chaining further registrations
     */
    <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer);

    /** Finish registration and build the channel bound to the registered payloads. */
    Channel<CustomPacketPayload> build();
}
