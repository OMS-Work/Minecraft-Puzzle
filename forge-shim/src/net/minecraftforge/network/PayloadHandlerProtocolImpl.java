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
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.network.payload.handler.PayloadHandlerFlow;
import net.minecraftforge.network.payload.handler.PayloadHandlerProtocol;
import net.minecraftforge.network.simple.handler.SimplePacket;

/**
 * Concrete {@link PayloadHandlerProtocol} for one network stage bound to a handler attribute key.
 *
 * <p>Opens a {@link PayloadHandlerFlow} for the requested packet direction; protocol switches
 * delegate back to the owning {@link PayloadConnectionImpl}.</p>
 *
 * @param <BUF>  buffer type carried by the protocol
 * @param <BASE> base payload type carried by the protocol
 */
final class PayloadHandlerProtocolImpl<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        implements PayloadHandlerProtocol<BUF, BASE> {

    private final PayloadConnectionImpl connection;
    private final NetworkProtocol<BUF> protocol;
    private final AttributeKey<?> key;

    PayloadHandlerProtocolImpl(PayloadConnectionImpl connection, NetworkProtocol<BUF> protocol,
                               AttributeKey<?> key) {
        this.connection = connection;
        this.protocol = protocol;
        this.key = key;
    }

    /** The network stage this protocol belongs to (diagnostics / future handshake use). */
    NetworkProtocol<BUF> networkProtocol() {
        return protocol;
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
