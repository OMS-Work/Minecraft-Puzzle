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
package net.minecraftforge.network;

import io.netty.util.AttributeKey;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.network.payload.handler.PayloadHandlerFlow;
import net.minecraftforge.network.payload.handler.PayloadHandlerProtocol;
import net.minecraftforge.network.simple.handler.SimplePacket;

import java.util.function.BiConsumer;

/**
 * Concrete {@link PayloadHandlerFlow} for one stage/direction combination on a handler protocol.
 *
 * <p>Registered payload entries accumulate on the owning {@link PayloadConnectionImpl};
 * {@link #build()} materializes the channel bound to every accumulated entry.</p>
 *
 * @param <BUF>  buffer type carried by the flow
 * @param <BASE> base payload type carried by the flow
 */
final class PayloadHandlerFlowImpl<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        implements PayloadHandlerFlow<BUF, BASE> {

    private final PayloadConnectionImpl connection;
    private final AttributeKey<?> key;
    private final PacketFlow flow;

    PayloadHandlerFlowImpl(PayloadConnectionImpl connection, AttributeKey<?> key, PacketFlow flow) {
        this.connection = connection;
        this.key = key;
        this.flow = flow;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type, StreamCodec<BUF, MSG> codec) {
        connection.addHandler((AttributeKey) key, null, type, codec, null, flow, false);
        return this;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> addMain(
            CustomPacketPayload.Type<MSG> type, StreamCodec<BUF, MSG> codec) {
        connection.addHandler((AttributeKey) key, null, type, codec, null, flow, true);
        return this;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <MSG extends BASE> PayloadHandlerFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type, StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
        connection.addHandler((AttributeKey) key, null, type, codec, consumer, flow, false);
        return this;
    }

    @Override
    public Channel<CustomPacketPayload> build() {
        return connection.build();
    }

    @Override
    public PayloadHandlerFlow<BUF, BASE> flow(PacketFlow direction) {
        return new PayloadHandlerFlowImpl<>(connection, key, direction);
    }

    @Override
    public <N extends FriendlyByteBuf, NEWBASE extends CustomPacketPayload>
            PayloadProtocol<N, NEWBASE> protocol(NetworkProtocol<N> protocol) {
        return connection.protocol(protocol);
    }

    @Override
    public <N extends FriendlyByteBuf, CTX,
            NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<N, NEWBASE> protocol(AttributeKey<CTX> key,
                                                        NetworkProtocol<N> protocol) {
        return connection.protocol(key, protocol);
    }
}
