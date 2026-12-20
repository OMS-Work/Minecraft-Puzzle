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
import net.minecraftforge.network.payload.PayloadFlow;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.network.payload.handler.PayloadHandlerProtocol;
import net.minecraftforge.network.simple.handler.SimplePacket;

import java.util.function.BiConsumer;

/**
 * Concrete {@link PayloadFlow} for one stage/direction combination.
 *
 * <p>Registered payload entries accumulate on the owning {@link PayloadConnectionImpl};
 * {@link #build()} materializes the channel bound to every accumulated entry.</p>
 *
 * @param <BUF>  buffer type carried by the flow
 * @param <BASE> base payload type carried by the flow
 */
final class PayloadFlowImpl<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        implements PayloadFlow<BUF, BASE> {

    private final PayloadConnectionImpl connection;
    private final PacketFlow flow;

    PayloadFlowImpl(PayloadConnectionImpl connection, PacketFlow flow) {
        this.connection = connection;
        this.flow = flow;
    }

    @Override
    public <MSG extends BASE> PayloadFlow<BUF, BASE> add(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
        connection.add(type, codec, consumer, flow);
        return this;
    }

    @Override
    public <MSG extends BASE> PayloadFlow<BUF, BASE> addMain(
            CustomPacketPayload.Type<MSG> type,
            StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
        connection.addMain(type, codec, consumer, flow);
        return this;
    }

    @Override
    public Channel<CustomPacketPayload> build() {
        return connection.build();
    }

    @Override
    public PayloadFlow<BUF, BASE> flow(PacketFlow direction) {
        return new PayloadFlowImpl<>(connection, direction);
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
