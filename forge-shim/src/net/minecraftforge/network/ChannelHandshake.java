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
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.ProtocolVersion;
import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * 真实连接上的通道版本握手：注册握手载荷 codec、按家族表达式校验远端版本，不匹配时在进世界前
 * 用可读错误断开连接。Fabric / NeoForge / Forge 三路桥接共用本校验路径。
 */
public final class ChannelHandshake {

    private static volatile boolean codecRegistered;

    private ChannelHandshake() {
    }

    /** Register the shared handshake payload codec once (idempotent). */
    public static void ensureCodecRegistered() {
        if (!codecRegistered) {
            synchronized (ChannelHandshake.class) {
                if (!codecRegistered) {
                    PayloadChannel.registerCodec(HandshakePayload.TYPE, HandshakePayload.CODEC);
                    codecRegistered = true;
                }
            }
        }
    }

    /**
     * Validate a server-side inbound handshake against the family channel.
     *
     * @return true when accepted; false when rejected and the connection was disconnected
     */
    public static boolean validateServer(ServerPlayer player, HandshakePayload payload) {
        ChannelService service = ChannelService.find(payload.channelId());
        if (service == null) {
            return true;
        }
        if (service.acceptsVersion(payload.version())) {
            return true;
        }
        String reason = ProtocolVersion.describeMismatch(service.acceptedExpression(), payload.version());
        System.out.println("[Puzzle] handshake rejected (server): " + reason);
        if (player != null && player.connection != null) {
            player.connection.disconnect(Component.literal(reason));
        }
        return false;
    }

    /**
     * Validate a client-side inbound handshake against the family channel.
     *
     * @return true when accepted; false when rejected and the connection was disconnected
     */
    public static boolean validateClient(HandshakePayload payload) {
        ChannelService service = ChannelService.find(payload.channelId());
        if (service == null) {
            return true;
        }
        if (service.acceptsVersion(payload.version())) {
            return true;
        }
        String reason = ProtocolVersion.describeMismatch(service.acceptedExpression(), payload.version());
        System.out.println("[Puzzle] handshake rejected (client): " + reason);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getConnection() != null) {
            minecraft.getConnection().getConnection().disconnect(Component.literal(reason));
        }
        return false;
    }

    /** Send the local channel version to the connecting player (server -> client). */
    public static void announceServer(ServerPlayer player, String channelId, String version) {
        ensureCodecRegistered();
        if (player != null && player.connection != null) {
            player.connection.send(new ClientboundCustomPayloadPacket(new HandshakePayload(channelId, version)));
        }
    }

    /** Send the local channel version to the server (client -> server). */
    public static void announceClient(String channelId, String version) {
        ensureCodecRegistered();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getConnection() != null) {
            minecraft.getConnection().send(new ServerboundCustomPayloadPacket(new HandshakePayload(channelId, version)));
        }
    }

    /** The handshake channel id shared by every loader. */
    public static final String HANDSHAKE_CHANNEL = "puzzle:handshake";

    /** Which logical side this JVM runs on, from the launcher target property. */
    private static LogicalSide localSide() {
        return "client".equals(System.getProperty("puzzle.side"))
                ? LogicalSide.CLIENT : LogicalSide.SERVER;
    }

    /**
     * Resolve (creating once) the side-aware handshake endpoint for this process. The advertised
     * version and accepted expression are overridable by system properties so a version-mismatch
     * scenario can be driven deterministically:
     *
     * <ul>
     *   <li>{@code puzzle.handshake.localVersion} — version this process advertises (default "1")</li>
     *   <li>{@code puzzle.handshake.accepted} — versions accepted on both sides (default local)</li>
     * </ul>
     */
    public static ChannelService ensureHandshakeEndpoint() {
        ensureCodecRegistered();
        ChannelService existing = ChannelService.find(HANDSHAKE_CHANNEL);
        if (existing != null) {
            return existing;
        }
        String local = System.getProperty("puzzle.handshake.localVersion", "1");
        String accepted = System.getProperty("puzzle.handshake.accepted", local);
        return ChannelService.endpoint(HANDSHAKE_CHANNEL, local, localSide(), accepted, accepted);
    }

    /**
     * On player login, announce this process's version over every registered family endpoint so
     * the connecting peer validates it before the player enters the world.
     */
    public static void announceAllToPlayer(ServerPlayer player) {
        ensureCodecRegistered();
        for (ChannelService service : ChannelService.endpoints()) {
            announceServer(player, service.channelId(), service.protocolVersion());
        }
    }

    /**
     * After a client-side handshake is accepted, echo this process's version back to the server
     * over the same channel so the server can validate it.
     */
    public static void announceAcceptedClient(HandshakePayload payload) {
        ChannelService service = ChannelService.find(payload.channelId());
        if (service != null) {
            announceClient(service.channelId(), service.protocolVersion());
        }
    }

    /**
     * Configuration-phase announcement: as soon as the server enters configuration with the
     * connecting client, send the local version over every family endpoint so the peer validates it
     * before the player ever enters the world.
     */
    public static void announceConfiguration(Connection connection) {
        ensureCodecRegistered();
        ensureHandshakeEndpoint();
        if (connection == null) {
            return;
        }
        for (ChannelService service : ChannelService.endpoints()) {
            connection.send(new ClientboundCustomPayloadPacket(
                    new HandshakePayload(service.channelId(), service.protocolVersion())));
        }
    }

    /**
     * Validate a client's inbound handshake against the server-side accepted expression,
     * disconnecting the raw connection on mismatch. Used during configuration before a
     * {@link ServerPlayer} exists.
     *
     * @return true when accepted; false when rejected and the connection was disconnected
     */
    public static boolean validateServerConnection(Connection connection, HandshakePayload payload) {
        ChannelService service = ChannelService.find(payload.channelId());
        if (service == null) {
            return true;
        }
        if (service.acceptsVersion(payload.version())) {
            return true;
        }
        String reason = mismatchReason(service, payload.version());
        System.out.println("[Puzzle] handshake rejected (server): " + reason);
        if (connection != null) {
            connection.disconnect(Component.literal(reason));
        }
        return false;
    }

    /**
     * Validate an inbound handshake against the client-side accepted expression during the
     * configuration phase, disconnecting the raw connection on mismatch. Unlike
     * {@link #validateClient(HandshakePayload)} this does not depend on {@code Minecraft.player}
     * (which is still null pre-world), so the rejection actually closes the connection.
     *
     * @return true when accepted; false when rejected and the connection was disconnected
     */
    public static boolean validateClientConnection(Connection connection, HandshakePayload payload) {
        ChannelService service = ChannelService.find(payload.channelId());
        if (service == null) {
            return true;
        }
        if (service.acceptsVersion(payload.version())) {
            return true;
        }
        String reason = mismatchReason(service, payload.version());
        System.out.println("[Puzzle] handshake rejected (client): " + reason);
        if (connection != null) {
            connection.disconnect(Component.literal(reason));
        }
        return false;
    }

    private static String mismatchReason(ChannelService service, String remoteVersion) {
        return "protocol version mismatch: local=" + service.protocolVersion()
                + ", remote=" + remoteVersion
                + ", accepted=" + service.acceptedExpression();
    }
}
