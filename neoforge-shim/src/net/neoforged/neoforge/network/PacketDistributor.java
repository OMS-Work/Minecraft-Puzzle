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
package net.neoforged.neoforge.network;

import java.util.List;

import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Outgoing packet helpers (1.21.1 NeoForge signatures with trailing payload varargs). */
public final class PacketDistributor {

    private PacketDistributor() {
    }

    private static void sendPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player != null && player.connection != null) {
            player.connection.send(new ClientboundCustomPayloadPacket(payload));
        }
    }

    private static void sendAll(MinecraftServer server, CustomPacketPayload payload) {
        if (server != null) {
            server.getPlayerList().broadcastAll(new ClientboundCustomPayloadPacket(payload));
        }
    }

    public static void sendToAll(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        sendAll(server, payload);
        if (payloads != null) {
            for (CustomPacketPayload extra : payloads) {
                sendAll(server, extra);
            }
        }
    }

    public static void sendToAllPlayers(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        sendToAll(payload, payloads);
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft == null || minecraft.getConnection() == null) {
            return;
        }
        minecraft.getConnection().send(new ServerboundCustomPayloadPacket(payload));
        if (payloads != null) {
            for (CustomPacketPayload extra : payloads) {
                minecraft.getConnection().send(new ServerboundCustomPayloadPacket(extra));
            }
        }
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        sendPlayer(player, payload);
        if (payloads != null) {
            for (CustomPacketPayload extra : payloads) {
                sendPlayer(player, extra);
            }
        }
    }

    /** Legacy reversed-order overload kept for older compat callers. */
    public static void sendToPlayer(CustomPacketPayload payload, ServerPlayer player) {
        sendPlayer(player, payload);
    }

    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (entity == null || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        level.getChunkSource().broadcast(entity, new ClientboundCustomPayloadPacket(payload));
        if (payloads != null) {
            for (CustomPacketPayload extra : payloads) {
                level.getChunkSource().broadcast(entity, new ClientboundCustomPayloadPacket(extra));
            }
        }
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (entity == null || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        level.getChunkSource().broadcastAndSend(entity, new ClientboundCustomPayloadPacket(payload));
        if (payloads != null) {
            for (CustomPacketPayload extra : payloads) {
                level.getChunkSource().broadcastAndSend(entity, new ClientboundCustomPayloadPacket(extra));
            }
        }
    }

    public static void sendToPlayersNear(ServerLevel level, ServerPlayer excluded, double x, double y, double z,
            double radius, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (level == null) {
            return;
        }
        double radiusSquared = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player == excluded || player.distanceToSqr(x, y, z) > radiusSquared) {
                continue;
            }
            sendPlayer(player, payload);
            if (payloads != null) {
                for (CustomPacketPayload extra : payloads) {
                    sendPlayer(player, extra);
                }
            }
        }
    }

    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos pos,
            CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (level == null || pos == null) {
            return;
        }
        List<ServerPlayer> players = level.getChunkSource().chunkMap.getPlayers(pos, false);
        for (ServerPlayer player : players) {
            sendPlayer(player, payload);
            if (payloads != null) {
                for (CustomPacketPayload extra : payloads) {
                    sendPlayer(player, extra);
                }
            }
        }
    }

    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (level == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            sendPlayer(player, payload);
            if (payloads != null) {
                for (CustomPacketPayload extra : payloads) {
                    sendPlayer(player, extra);
                }
            }
        }
    }

    /** Legacy tracking overloads kept for older compat callers. */
    public static void sendToAllTracking(CustomPacketPayload payload, Entity entity) {
        sendToPlayersTrackingEntity(entity, payload);
    }

    public static void sendToAllTracking(CustomPacketPayload payload, Object target) {
        sendToAll(payload);
    }
}
