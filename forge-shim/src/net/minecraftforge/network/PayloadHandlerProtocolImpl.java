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
