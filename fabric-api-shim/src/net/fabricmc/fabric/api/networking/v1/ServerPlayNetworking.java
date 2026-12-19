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
package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Server-side networking: payloads are sent as vanilla custom-payload packets. */
public final class ServerPlayNetworking {

    private ServerPlayNetworking() {
    }

    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    public interface Context {
        ServerPlayer player();

        PacketSender responseSender();

        net.minecraft.server.MinecraftServer server();
    }

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        net.fabricmc.fabric.impl.networking.PayloadChannel.registerServerHandler(type, handler);
        return true;
    }

    public static PlayPayloadHandler<?> unregisterGlobalReceiver(
            net.minecraft.resources.ResourceLocation id) {
        return net.fabricmc.fabric.impl.networking.PayloadChannel.unregisterServerHandler(id);
    }

    public static <T extends CustomPacketPayload> boolean registerReceiver(
            ServerPlayer player, CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        net.fabricmc.fabric.impl.networking.PayloadChannel.registerServerHandler(type, handler);
        return true;
    }

    public static PlayPayloadHandler<?> unregisterReceiver(
            ServerPlayer player, net.minecraft.resources.ResourceLocation id) {
        return net.fabricmc.fabric.impl.networking.PayloadChannel.unregisterServerHandler(id);
    }

    /** Types with a registered global receiver (Fabric API surface used by mod self-checks). */
    public static java.util.Set<net.minecraft.resources.ResourceLocation> getGlobalReceivers() {
        return net.fabricmc.fabric.impl.networking.PayloadChannel.serverHandlerIds();
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> getReceived(ServerPlayer player) {
        return getGlobalReceivers();
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> getReceived(
            net.minecraft.server.network.ServerGamePacketListenerImpl handler) {
        return getGlobalReceivers();
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> getSendable(ServerPlayer player) {
        return net.fabricmc.fabric.impl.networking.PayloadChannel.codecIds();
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> getSendable(
            net.minecraft.server.network.ServerGamePacketListenerImpl handler) {
        return net.fabricmc.fabric.impl.networking.PayloadChannel.codecIds();
    }

    public static boolean canSend(ServerPlayer player, net.minecraft.resources.ResourceLocation id) {
        return player != null && player.connection != null;
    }

    public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return canSend(player, type == null ? null : type.id());
    }

    public static boolean canSend(net.minecraft.server.network.ServerGamePacketListenerImpl handler,
                                  net.minecraft.resources.ResourceLocation id) {
        return handler != null && handler.player != null && handler.player.connection != null;
    }

    public static boolean canSend(net.minecraft.server.network.ServerGamePacketListenerImpl handler,
                                  CustomPacketPayload.Type<?> type) {
        return canSend(handler, type == null ? null : type.id());
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> net.minecraft.network.protocol.Packet<
            net.minecraft.network.protocol.game.ClientGamePacketListener> createS2CPacket(T payload) {
        return (net.minecraft.network.protocol.Packet<
                net.minecraft.network.protocol.game.ClientGamePacketListener>)
                (Object) new ClientboundCustomPayloadPacket(payload);
    }

    public static PacketSender getSender(ServerPlayer player) {
        return new PacketSender() {
            @Override
            public net.minecraft.network.protocol.Packet<?> createPacket(CustomPacketPayload payload) {
                return new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(payload);
            }

            @Override
            public void sendPacket(CustomPacketPayload payload) {
                send(player, payload);
            }

            @Override
            public void sendPacket(net.minecraft.network.protocol.Packet<?> packet) {
                player.connection.send(packet);
            }

            @Override
            public void disconnect(net.minecraft.network.chat.Component reason) {
                player.connection.disconnect(reason);
            }
        };
    }

    public static PacketSender getSender(
            net.minecraft.server.network.ServerGamePacketListenerImpl handler) {
        return getSender(handler.player);
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        player.connection.send(new ClientboundCustomPayloadPacket(payload));
    }
}
