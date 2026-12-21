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

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Forge SimpleChannel 第三路入站桥接（真实连接）。 */
public final class ForgePayloadBridge {

    private ForgePayloadBridge() {
    }

    /** Client-side dispatch (payload arrived on the client). Returns true when a handler ran. */
    public static boolean handle(CustomPacketPayload payload) {
        return dispatch(payload, NetworkDirection.SERVER_TO_CLIENT, null, InboundPeer.clientConnection());
    }

    /** Server-side dispatch (payload arrived on the server from a player). */
    public static boolean handleServer(CustomPacketPayload payload, ServerPlayer player) {
        return dispatch(payload, NetworkDirection.CLIENT_TO_SERVER, player,
                player == null ? null : InboundPeer.connectionOf(player.connection));
    }

    /** Server-side configuration-phase dispatch: no ServerPlayer exists yet, so the raw Connection is used to disconnect on a version mismatch. */
    public static boolean handleServerConnection(Connection connection, CustomPacketPayload payload) {
        if (payload == null || payload.type() == null) {
            return false;
        }
        if (payload instanceof HandshakePayload handshake) {
            // Record the remote-advertised channel/version before validation so the channel's
            // VersionTest and isRemotePresent can consult the negotiated remote list.
            recordRemoteAnnouncement(connection, handshake);
            // Consume the handshake either way: a rejection already disconnected the connection.
            ChannelHandshake.validateServerConnection(connection, handshake);
            return true;
        }
        return dispatch(payload, NetworkDirection.CLIENT_TO_SERVER, null, connection);
    }

    /** Client-side configuration-phase dispatch: the raw Connection is passed in because Minecraft.player is still null pre-world; the handshake mismatch disconnects the raw connection directly. */
    public static boolean handleClientConnection(Connection connection, CustomPacketPayload payload) {
        if (payload == null || payload.type() == null) {
            return false;
        }
        if (payload instanceof HandshakePayload handshake) {
            // Record the remote-advertised channel/version before validation so the channel's
            // VersionTest and isRemotePresent can consult the negotiated remote list.
            recordRemoteAnnouncement(connection, handshake);
            // Consume the handshake either way: a rejection already disconnected the connection.
            ChannelHandshake.validateClientConnection(connection, handshake);
            return true;
        }
        return dispatch(payload, NetworkDirection.SERVER_TO_CLIENT, null, connection);
    }

    private static boolean dispatch(CustomPacketPayload payload, NetworkDirection arrived,
                                    ServerPlayer player) {
        return dispatch(payload, arrived, player, null);
    }

    private static boolean dispatch(CustomPacketPayload payload, NetworkDirection arrived,
                                    ServerPlayer player, Connection connection) {
        if (payload == null || payload.type() == null) {
            return false;
        }
        // Shared version handshake: validate against the family channel and disconnect on mismatch.
        if (payload instanceof HandshakePayload handshake) {
            Connection active = connection != null ? connection
                    : (player == null ? null : InboundPeer.connectionOf(player.connection));
            recordRemoteAnnouncement(active, handshake);
            if (player != null) {
                return ChannelHandshake.validateServer(player, handshake);
            }
            boolean accepted = ChannelHandshake.validateClient(handshake);
            if (accepted) {
                // Accepted: echo this process's version back so the server can validate it too.
                ChannelHandshake.announceAcceptedClient(handshake);
            }
            return accepted;
        }
        // Modern payload channel: resolve the owning channel by payload type id first.
        PayloadChannelShim payloadChannel = PayloadChannelShim.byType(payload.type().id());
        if (payloadChannel != null) {
            InboundPeer.Peer previous = InboundPeer.swap(
                    new InboundPeer.Peer(connection, player));
            try {
                CustomPayloadEvent.Context context = CustomPayloadEvent.Context.fromMessageContext(
                        PayloadChannelShim.inboundContext(arrived), connection, player);
                return payloadChannel.dispatch(payload, context);
            } finally {
                InboundPeer.swap(previous);
            }
        }
        // Legacy SimpleChannel path: service keyed by channel id string.
        String channelId = payload.type().id().toString();
        ChannelService service = ChannelService.find(channelId);
        if (service == null) {
            return false;
        }
        InboundPeer.Peer previous = InboundPeer.swap(
                new InboundPeer.Peer(connection, player));
        try {
            service.dispatchInboundObject(payload, arrived, "real");
        } finally {
            InboundPeer.swap(previous);
        }
        return true;
    }

    /** Record the remote-advertised channel/version so channel negotiation can consult it. */
    private static void recordRemoteAnnouncement(Connection connection, HandshakePayload handshake) {
        if (connection == null || handshake == null || handshake.channelId() == null) {
            return;
        }
        try {
            ResourceLocation channel = ResourceLocation.parse(handshake.channelId());
            int version = parseIntVersion(handshake.version());
            PayloadChannelShim.recordRemote(connection, channel, version);
        } catch (RuntimeException ignored) {
            // Malformed announcement: leave the remote list unchanged.
        }
    }

    /** Parse an advertised protocol version; non-numeric expressions fall back to {@code -1}. */
    private static int parseIntVersion(String version) {
        if (version == null) {
            return -1;
        }
        try {
            return Integer.parseInt(version.trim());
        } catch (RuntimeException ignored) {
            return -1;
        }
    }
}
