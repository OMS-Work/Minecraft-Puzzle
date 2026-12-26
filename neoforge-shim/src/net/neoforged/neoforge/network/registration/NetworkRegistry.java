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
package net.neoforged.neoforge.network.registration;

import java.util.List;
import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/**
 * Minimal bridge for the NeoForge payload registry. Puzzle shares one process-wide payload codec
 * registry between Fabric and NeoForge mods; in the local/integrated-server case both sides agree
 * on the registered channels, so a channel is considered available when a codec is registered.
 */
public final class NetworkRegistry {

    public static final List<Integer> SUPPORTED_COMMON_NETWORKING_VERSIONS = List.of(1);

    private NetworkRegistry() {
    }

    public static boolean hasChannel(ICommonPacketListener listener, ResourceLocation channel) {
        return listener != null && PayloadChannel.codecIds().contains(channel);
    }

    public static boolean hasChannel(Connection connection, net.minecraft.network.ConnectionProtocol protocol,
            ResourceLocation channel) {
        return connection != null && PayloadChannel.codecIds().contains(channel);
    }

    public static StreamCodec<? super FriendlyByteBuf, ? extends CustomPacketPayload> getCodec(ResourceLocation id,
            net.minecraft.network.ConnectionProtocol protocol, PacketFlow flow) {
        return PayloadChannel.codec(id);
    }

    public static boolean isModdedPayload(CustomPacketPayload payload) {
        return payload != null && PayloadChannel.codecIds().contains(payload.type().id());
    }

    public static java.util.Set<ResourceLocation> getCommonPlayChannels(PacketFlow flow) {
        return PayloadChannel.codecIds();
    }
}
