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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.payload.PayloadConnection;
import net.minecraftforge.network.payload.PayloadEntry;
import net.minecraftforge.network.payload.PayloadProtocol;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Concrete {@link PayloadConnection} backing {@code ChannelBuilder.payloadChannel()}.
 *
 * <p>Accumulates payload entries registered through the protocol/flow chain; {@link #build()}
 * materializes the {@link PayloadChannelShim} and binds every accumulated entry to it. The channel
 * is created once, matching upstream {@code PayloadChannel.Builder} behaviour.</p>
 */
final class PayloadConnectionImpl implements PayloadConnection<CustomPacketPayload> {

    private final ResourceLocation name;
    private final int protocolVersion;
    private final boolean optional;
    private final Channel.VersionTest clientAccepted;
    private final Channel.VersionTest serverAccepted;

    private final List<PayloadEntry<?, ?>> pending = new ArrayList<>();
    private PayloadChannelShim channel;

    PayloadConnectionImpl(ResourceLocation name, int protocolVersion, boolean optional,
                          Channel.VersionTest clientAccepted, Channel.VersionTest serverAccepted) {
        this.name = name;
        this.protocolVersion = protocolVersion;
        this.optional = optional;
        this.clientAccepted = clientAccepted;
        this.serverAccepted = serverAccepted;
    }

    @Override
    public <BUF extends FriendlyByteBuf, NEWBASE extends CustomPacketPayload>
            PayloadProtocol<BUF, NEWBASE> protocol(NetworkProtocol<BUF> protocol) {
        return new PayloadProtocolImpl<>(this, protocol);
    }

    /** Record a payload entry registered on one of the connection's flows. */
    synchronized <BUF extends FriendlyByteBuf, MSG extends CustomPacketPayload> void add(
            CustomPacketPayload.Type<MSG> type, StreamCodec<BUF, MSG> codec,
            BiConsumer<MSG, CustomPayloadEvent.Context> consumer, PacketFlow flow) {
        pending.add(new PayloadEntry<>(type, codec, consumer, flow));
    }

    /** Materialize the channel and bind all accumulated entries to it. */
    synchronized Channel<CustomPacketPayload> build() {
        if (channel == null) {
            channel = new PayloadChannelShim(name, protocolVersion, optional,
                    clientAccepted, serverAccepted);
        }
        for (PayloadEntry<?, ?> entry : pending) {
            channel.register(entry);
        }
        pending.clear();
        return channel;
    }
}
