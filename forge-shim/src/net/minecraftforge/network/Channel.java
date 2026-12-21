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

import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.Objects;

/** Forge Channel 抽象基类（1.21.1 形状）。 */
public abstract class Channel<MSG> {

    protected final ResourceLocation name;
    protected final int protocolVersion;

    protected Channel(ResourceLocation name, int protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
    }

    /** The channel identifier advertised during the handshake. */
    public ResourceLocation getName() {
        return name;
    }

    /** The impl protocol version advertised during login. */
    public int getProtocolVersion() {
        return protocolVersion;
    }

    /** Whether the remote endpoint on the given connection knows this channel. */
    public boolean isRemotePresent(Connection connection) {
        return connection != null;
    }

    /** Encode {@code message} into {@code buf} using this channel's registered codec. */
    public abstract void encode(FriendlyByteBuf buf, MSG message);

    /** Send {@code message} over the given connection (payload wrapped in a vanilla custom packet). */
    public void send(MSG message, Connection connection) {
        if (message == null || connection == null) {
            return;
        }
        Packet<?> packet = toVanillaPacket(connection, message);
        if (packet != null) {
            connection.send(packet);
        }
    }

    /** Send {@code message} back to the peer that owns the given context. */
    public void reply(MSG message, CustomPayloadEvent.Context context) {
        if (message == null || context == null) {
            return;
        }
        Connection connection = context.getConnection();
        if (connection != null) {
            connection.send(toVanillaPacket(connection, message));
        }
    }

    /** Wrap a channel message in the vanilla custom-payload packet for this connection's flow. */
    protected Packet<?> toVanillaPacket(Connection connection, MSG message) {
        if (message instanceof CustomPacketPayload payload) {
            if (connection != null && connection.getReceiving() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) {
                return new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(payload);
            }
            return new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(payload);
        }
        return null;
    }

    /** Version compatibility predicate used during the login handshake. */
    @FunctionalInterface
    public interface VersionTest {

        /** Accept a vanilla (unmodified) remote connection. */
        VersionTest ACCEPT_VANILLA = (status, version) -> status == Status.VANILLA;

        /** Accept a modded remote that does not list this channel. */
        VersionTest ACCEPT_MISSING = (status, version) -> status == Status.MISSING;

        /** Accept only an exact protocol-version match against a present channel. */
        static VersionTest exact(int version) {
            return (status, remoteVersion) -> status == Status.PRESENT && version == remoteVersion;
        }

        /** Test whether the remote side may connect. */
        boolean accepts(Status status, int remoteVersion);

        /** Logical negation of this test. */
        default VersionTest negate() {
            return (status, version) -> !accepts(status, version);
        }

        /** Short-circuiting logical AND with another test. */
        default VersionTest and(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) && other.accepts(status, version);
        }

        /** Short-circuiting logical OR with another test. */
        default VersionTest or(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) || other.accepts(status, version);
        }

        /** Whether the remote knows about this channel. */
        enum Status {
            /** Remote is unmodified vanilla; no channel list was exchanged. */
            VANILLA,
            /** Remote is modded but its channel list does not include this channel. */
            MISSING,
            /** Remote sent the channel list and this channel is present. */
            PRESENT
        }
    }
}
