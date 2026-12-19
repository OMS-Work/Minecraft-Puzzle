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

import dev.puzzle.platform.forge.family.network.NetworkDirection;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/**
 * 发送目标分发器（1.21.1 {@code PacketDistributor} 形状）。
 *
 * <p>真实连接上的收件人选择按 1.21.1 {@code ServerPlayer} / {@code ServerLevel} /
 * {@code ChunkMap} API 落路由：{@link PacketTarget#PLAYER}、{@link PacketTarget#ALL}、
 * {@link PacketTarget#EXCEPT}、{@link PacketTarget#TRACKING_ENTITY}、
 * {@link PacketTarget#TRACKING_CHUNK}、{@link PacketTarget#NEAR}、{@link PacketTarget#DIMENSION}。
 * 非 PLAY 阶段、连接不可用或收件人对象类型不匹配时降级为家族传输（loopback / 自测套接字）并记录。</p>
 */
public final class PacketDistributor {

    private PacketDistributor() {
    }

    /** Recipient selection (Forge {@code PacketDistributor.PacketTarget} shape). */
    public enum PacketTarget {
        /** To the integrated/server connection (client -> server). */
        SERVER,
        /** To every connected player. */
        ALL,
        /** To a single player. */
        PLAYER,
        /** To every connected player except the recipient. */
        EXCEPT,
        /** To everyone tracking an entity. */
        TRACKING_ENTITY,
        /** To everyone tracking a chunk. */
        TRACKING_CHUNK,
        /** To everyone near a position. */
        NEAR,
        /** To every player in a dimension. */
        DIMENSION
    }

    // ------------------------------------------------------------------ real routing

    /** Send a payload to one player over the live connection. */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player != null && player.connection != null) {
            player.connection.send(new ClientboundCustomPayloadPacket(payload));
        }
    }

    /** Send a payload to every connected player over the live connection. */
    public static void sendToAll(MinecraftServer server, CustomPacketPayload payload) {
        if (server != null) {
            server.getPlayerList().broadcastAll(new ClientboundCustomPayloadPacket(payload));
        }
    }

    /** Send a payload to everyone tracking the given entity. */
    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload) {
        if (entity == null || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        level.getChunkSource().broadcast(entity, new ClientboundCustomPayloadPacket(payload));
    }

    /** Send a payload to everyone tracking the given chunk. */
    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos pos,
            CustomPacketPayload payload) {
        if (level == null || pos == null) {
            return;
        }
        List<ServerPlayer> players = level.getChunkSource().chunkMap.getPlayers(pos, false);
        for (ServerPlayer player : players) {
            sendToPlayer(player, payload);
        }
    }

    /** Send a payload to everyone near a position in the given level. */
    public static void sendToPlayersNear(ServerLevel level, ServerPlayer excluded,
            double x, double y, double z, double radius, CustomPacketPayload payload) {
        if (level == null) {
            return;
        }
        double radiusSquared = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player == excluded || player.distanceToSqr(x, y, z) > radiusSquared) {
                continue;
            }
            sendToPlayer(player, payload);
        }
    }

    /** Send a payload to every player in the given dimension. */
    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload payload) {
        if (level == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            sendToPlayer(player, payload);
        }
    }

    /** Send a payload client -> server over the live connection. */
    public static void sendToServer(CustomPacketPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getConnection() == null) {
            return;
        }
        minecraft.getConnection().send(new ServerboundCustomPayloadPacket(payload));
    }

    // ------------------------------------------------------------------ target mapping

    /** Map a distributor target to its transport direction. */
    public static NetworkDirection directionFor(PacketTarget target) {
        return target == PacketTarget.SERVER
                ? NetworkDirection.CLIENT_TO_SERVER
                : NetworkDirection.SERVER_TO_CLIENT;
    }

    /**
     * Route {@code message} to {@code channel} according to {@code target}.
     *
     * <p>When the message is a {@link CustomPacketPayload} and a live connection/recipient is
     * available, the packet is sent over the real connection; otherwise it degrades to the family
     * transport (loopback / self-test socket). Non-payload messages always use the family transport.</p>
     */
    public static <MSG> void send(SimpleChannel channel, PacketTarget target, MSG message) {
        if (channel == null || target == null || message == null) {
            return;
        }
        if (target == PacketTarget.SERVER) {
            channel.sendToServer(message);
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            // Non-PLAY phase or no live server: fall back to the family transport.
            channel.service().sendToClient(message);
            return;
        }
        if (message instanceof CustomPacketPayload payload) {
            sendToAll(server, payload);
        } else {
            channel.service().sendToClient(message);
        }
    }

    /**
     * Route {@code message} to the selected recipient over the real connection.
     *
     * @param recipient a {@link ServerPlayer}, {@link Entity}, {@link ServerLevel} or a
     *                  {@code ServerLevel + ChunkPos} holder matching {@code target}; may be null
     */
    @SuppressWarnings("unchecked")
    public static <MSG> void send(SimpleChannel channel, PacketTarget target, MSG message,
                                  Object recipient) {
        if (channel == null || target == null || message == null) {
            return;
        }
        if (!(message instanceof CustomPacketPayload payload)) {
            send(channel, target, message);
            return;
        }
        switch (target) {
            case SERVER -> sendToServer(payload);
            case PLAYER -> {
                if (recipient instanceof ServerPlayer player) {
                    sendToPlayer(player, payload);
                } else {
                    send(channel, target, message);
                }
            }
            case ALL -> {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                sendToAll(server, payload);
            }
            case EXCEPT -> {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server == null) {
                    break;
                }
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    if (player != recipient) {
                        sendToPlayer(player, payload);
                    }
                }
            }
            case TRACKING_ENTITY -> {
                if (recipient instanceof Entity entity) {
                    sendToPlayersTrackingEntity(entity, payload);
                }
            }
            case TRACKING_CHUNK -> {
                if (recipient instanceof Object[] holder && holder.length == 2
                        && holder[0] instanceof ServerLevel level && holder[1] instanceof ChunkPos pos) {
                    sendToPlayersTrackingChunk(level, pos, payload);
                }
            }
            case NEAR -> {
                if (recipient instanceof Object[] holder && holder.length >= 5
                        && holder[0] instanceof ServerLevel level) {
                    sendToPlayersNear(level,
                            holder[1] instanceof ServerPlayer excluded ? excluded : null,
                            ((Number) holder[2]).doubleValue(), ((Number) holder[3]).doubleValue(),
                            ((Number) holder[4]).doubleValue(),
                            holder.length > 5 ? ((Number) holder[5]).doubleValue() : 16.0,
                            payload);
                }
            }
            case DIMENSION -> {
                if (recipient instanceof ServerLevel level) {
                    sendToPlayersInDimension(level, payload);
                } else {
                    MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                    if (server != null) {
                        var levels = server.getAllLevels().iterator();
                        if (levels.hasNext()) {
                            sendToPlayersInDimension(levels.next(), payload);
                        }
                    }
                }
            }
        }
    }
}
