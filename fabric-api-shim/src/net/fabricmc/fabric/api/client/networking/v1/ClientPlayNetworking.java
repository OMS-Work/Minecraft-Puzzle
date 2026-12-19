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
package net.fabricmc.fabric.api.client.networking.v1;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.resources.ResourceLocation;

/** Client-side networking: receivers are dispatched by a patched vanilla packet handler. */
public final class ClientPlayNetworking {

    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    public interface Context {
        Minecraft client();

        LocalPlayer player();

        net.fabricmc.fabric.api.networking.v1.PacketSender responseSender();
    }

    /** Legacy (1.20.1) receiver signature: older mods still pass a channel id and a raw buffer handler. */
    public interface PlayChannelHandler {
        void receive(Minecraft client, ClientPacketListener handler,
                     net.minecraft.network.FriendlyByteBuf buf,
                     net.minecraft.network.PacketSender responseSender);
    }

    public static boolean registerGlobalReceiver(ResourceLocation channel, PlayChannelHandler handler) {
        CustomPacketPayload.Type<LegacyPayload> type = new CustomPacketPayload.Type<>(channel);
        registerGlobalReceiver(type, (payload, context) -> {
            if (payload instanceof LegacyPayload legacy) {
                handler.receive(Minecraft.getInstance(), Minecraft.getInstance().getConnection(),
                        new net.minecraft.network.FriendlyByteBuf(
                                io.netty.buffer.Unpooled.wrappedBuffer(legacy.data)),
                        null);
            }
        });
        return true;
    }

    /** Payload wrapper used by the legacy channel API. */
    public record LegacyPayload(ResourceLocation id, byte[] data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<LegacyPayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.parse("puzzle:legacy"));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return new CustomPacketPayload.Type<>(id);
        }
    }

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        PayloadChannel.registerHandler(type, handler);
        return true;
    }

    public static PlayPayloadHandler<?> unregisterGlobalReceiver(ResourceLocation id) {
        return PayloadChannel.unregisterHandler(id);
    }

    public static <T extends CustomPacketPayload> boolean registerReceiver(
            CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        return registerGlobalReceiver(type, handler);
    }

    @SuppressWarnings("rawtypes")
    public static PlayPayloadHandler<?> unregisterReceiver(ResourceLocation id) {
        return PayloadChannel.unregisterHandler(id);
    }

    private ClientPlayNetworking() {
    }

    public static void send(CustomPacketPayload payload) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() != null) {
            client.getConnection().send(new ServerboundCustomPayloadPacket(payload));
        }
    }

    /** Types with a registered global receiver (Fabric API surface used by mod self-checks). */
    public static java.util.Set<ResourceLocation> getGlobalReceivers() {
        return PayloadChannel.clientHandlerIds();
    }

    public static java.util.Set<ResourceLocation> getReceived() throws IllegalStateException {
        return getGlobalReceivers();
    }

    public static java.util.Set<ResourceLocation> getSendable() throws IllegalStateException {
        return PayloadChannel.codecIds();
    }

    public static boolean canSend(ResourceLocation id) throws IllegalArgumentException {
        Minecraft client = Minecraft.getInstance();
        return client.getConnection() != null;
    }

    public static boolean canSend(CustomPacketPayload.Type<?> type) {
        return canSend(type == null ? null : type.id());
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> Packet<ServerGamePacketListener> createC2SPacket(T payload) {
        return (Packet<ServerGamePacketListener>) (Object) new ServerboundCustomPayloadPacket(payload);
    }

    public static net.fabricmc.fabric.api.networking.v1.PacketSender getSender() throws IllegalStateException {
        Minecraft client = Minecraft.getInstance();
        return new net.fabricmc.fabric.api.networking.v1.PacketSender() {
            @Override
            public Packet<?> createPacket(CustomPacketPayload payload) {
                return new ServerboundCustomPayloadPacket(payload);
            }

            @Override
            public void sendPacket(CustomPacketPayload payload) {
                if (client.getConnection() != null) {
                    client.getConnection().send(new ServerboundCustomPayloadPacket(payload));
                }
            }

            @Override
            public void sendPacket(Packet<?> packet) {
                if (client.getConnection() != null) {
                    client.getConnection().send(packet);
                }
            }

            @Override
            public void disconnect(Component reason) {
                if (client.getConnection() != null) {
                    client.getConnection().getConnection().disconnect(reason);
                }
            }
        };
    }
}
