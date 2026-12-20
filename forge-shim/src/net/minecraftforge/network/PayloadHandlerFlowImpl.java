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
