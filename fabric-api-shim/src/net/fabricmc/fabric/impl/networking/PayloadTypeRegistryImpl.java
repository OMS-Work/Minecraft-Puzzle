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
package net.fabricmc.fabric.impl.networking;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Permissive payload type registry matching the module's public surface. */
public class PayloadTypeRegistryImpl<B extends FriendlyByteBuf> implements PayloadTypeRegistry {

    public static final PayloadTypeRegistryImpl<FriendlyByteBuf> CONFIGURATION_C2S =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.CONFIGURATION, PacketFlow.SERVERBOUND);
    public static final PayloadTypeRegistryImpl<FriendlyByteBuf> CONFIGURATION_S2C =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.CONFIGURATION, PacketFlow.CLIENTBOUND);
    public static final PayloadTypeRegistryImpl<RegistryFriendlyByteBuf> PLAY_C2S =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.PLAY, PacketFlow.SERVERBOUND);
    public static final PayloadTypeRegistryImpl<RegistryFriendlyByteBuf> PLAY_S2C =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.PLAY, PacketFlow.CLIENTBOUND);

    private final Map<ResourceLocation, CustomPacketPayload.TypeAndCodec<?, ?>> types = new HashMap<>();
    private final ConnectionProtocol state;
    private final PacketFlow side;

    private PayloadTypeRegistryImpl(ConnectionProtocol state, PacketFlow side) {
        this.state = state;
        this.side = side;
    }

    @Override
    public CustomPacketPayload.TypeAndCodec register(CustomPacketPayload.Type type, StreamCodec codec) {
        PayloadChannel.registerCodec(type, codec);
        CustomPacketPayload.TypeAndCodec value = new CustomPacketPayload.TypeAndCodec(type, codec);
        if (type != null && type.id() != null) {
            types.put(type.id(), value);
        }
        return value;
    }

    public CustomPacketPayload.TypeAndCodec<?, ?> get(ResourceLocation id) {
        return types.get(id);
    }

    public CustomPacketPayload.TypeAndCodec<?, ?> get(CustomPacketPayload.Type<?> type) {
        return type == null ? null : types.get(type.id());
    }

    public ConnectionProtocol getPhase() {
        return state;
    }

    public PacketFlow getSide() {
        return side;
    }
}
