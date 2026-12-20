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
package net.minecraftforge.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;

import java.util.function.BiConsumer;

/**
 * Forge 1.21.1 {@code PayloadFlow}（单方向载荷登记流形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.payload.PayloadFlow}：在选定阶段与方向上
 * 用 {@link #add(CustomPacketPayload.Type, StreamCodec, BiConsumer)} 登记载荷类型、编解码器与
 * 入站处理器；{@link #build()} 产出绑定这些载荷的 {@link Channel}。处理器第二参数为
 * {@link CustomPayloadEvent.Context}，与上一轮补齐的 Context 语义对接。</p>
 *
 * @param <BUF>  buffer type carried by the flow
 * @param <BASE> base payload type carried by the flow
 */
public interface PayloadFlow<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        extends PayloadProtocol<BUF, BASE> {

    /**
     * Register a payload type on this flow.
     *
     * @param type     payload type registry key
     * @param codec    stream codec for the payload
     * @param consumer inbound handler invoked with the decoded payload and its context
     * @param <MSG>    concrete payload type
     * @return this flow for chaining further registrations
     */
    <MSG extends BASE> PayloadFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer);

    /**
     * Register a payload type marked as main-thread handler (upstream {@code addMain}).
     *
     * <p>Honest limitation: this shim does not yet distinguish main-thread vs network-thread
     * handlers; both run through the attached {@code RealConnectionDispatcher}. The marker is
     * preserved for shape compatibility.
     */
    default <MSG extends BASE> PayloadFlow<BUF, BASE> addMain(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
        return add(type, codec, consumer);
    }

    /** Finish registration and build the channel bound to the registered payloads. */
    Channel<CustomPacketPayload> build();
}
