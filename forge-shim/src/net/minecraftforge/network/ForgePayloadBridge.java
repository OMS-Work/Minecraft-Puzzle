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

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Forge {@code SimpleChannel} 第三路入站桥接（真实连接）。
 *
 * <p>Fabric {@code PayloadChannel} 与 NeoForge {@code NeoForgePayloads} 之外，真实连接上的
 * Forge 通道帧按 payload 类型 id 定位家族 {@link ChannelService}，已由平台 codec 解码的消息对象
 * 经 {@link ChannelService#dispatchInboundObject} 统一分派到家族 handler。平台类型只出现在本 shim
 * 层；家族内核不引用任何 Forge / 原版类型。</p>
 *
 * <p>线格式对齐 Forge 1.21.1 {@code SimpleChannel}：消息体前导一个 varint 判别索引；这里
 * 判别索引对应注册时绑定的整数消息 id，跨端以 payload 类型 id 寻址。</p>
 */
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

    /**
     * Server-side configuration-phase dispatch: no {@link ServerPlayer} exists yet, so the raw
     * {@link Connection} is used to disconnect on a version mismatch.
     */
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

    /**
     * Client-side configuration-phase dispatch: the raw {@link Connection} is passed in because
     * {@code Minecraft.player} is still null pre-world; the handshake mismatch disconnects the
     * raw connection directly. Non-handshake payloads fall through to the normal client dispatch.
     */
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
