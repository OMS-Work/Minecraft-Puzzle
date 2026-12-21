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
package net.fabricmc.fabric.api.networking.v1;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

/** Configuration-phase server networking. */
public final class ServerConfigurationNetworking {

    public interface ConfigurationPacketHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    public interface Context {
        ServerConfigurationPacketListenerImpl handler();

        MinecraftServer server();

        PacketSender responseSender();
    }

    private ServerConfigurationNetworking() {
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> type, ConfigurationPacketHandler<T> handler) {
        PayloadChannel.registerServerHandler(type, (payload, context) ->
                handler.receive((T) payload, new Context() {
                    @Override
                    public ServerConfigurationPacketListenerImpl handler() {
                        return null;
                    }

                    @Override
                    public MinecraftServer server() {
                        return null;
                    }

                    @Override
                    public PacketSender responseSender() {
                        return null;
                    }
                }));
        return true;
    }

    public static <T extends CustomPacketPayload> boolean registerReceiver(
            ServerConfigurationPacketListenerImpl handler, CustomPacketPayload.Type<T> type,
            ConfigurationPacketHandler<T> packetHandler) {
        return registerGlobalReceiver(type, packetHandler);
    }

    public static java.util.Set<ResourceLocation> getGlobalReceivers() {
        return PayloadChannel.serverHandlerIds();
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> Packet<net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener>
            createS2CPacket(T payload) {
        return (Packet<net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener>)
                (Object) new ClientboundCustomPayloadPacket(payload);
    }

    public static void send(ServerConfigurationPacketListenerImpl handler, CustomPacketPayload payload) {
        if (handler != null && payload != null) {
            handler.send(new ClientboundCustomPayloadPacket(payload));
        }
    }

    public static MinecraftServer getServer(ServerConfigurationPacketListenerImpl handler) {
        return null;
    }

    public static boolean canSend(ServerConfigurationPacketListenerImpl handler, ResourceLocation id) {
        return handler != null;
    }

    public static boolean canSend(ServerConfigurationPacketListenerImpl handler, CustomPacketPayload.Type<?> type) {
        return handler != null && type != null;
    }
}
