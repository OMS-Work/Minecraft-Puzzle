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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Wraps vanilla's custom-payload codec so payload types registered by mods can actually be encoded and decoded. */
public final class WrappedPayloadCodec
        implements StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> {

    private final StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> delegate;

    public WrappedPayloadCodec(StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> delegate) {
        this.delegate = delegate;
    }

    @Override
    public ClientboundCustomPayloadPacket decode(RegistryFriendlyByteBuf buffer) {
        buffer.markReaderIndex();
        ResourceLocation id = buffer.readResourceLocation();
        StreamCodec<FriendlyByteBuf, CustomPacketPayload> codec = PayloadChannel.codec(id);
        if (codec == null) {
            buffer.resetReaderIndex();
            return delegate.decode(buffer);
        }
        return new ClientboundCustomPayloadPacket(codec.decode(buffer));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void encode(RegistryFriendlyByteBuf buffer, ClientboundCustomPayloadPacket packet) {
        CustomPacketPayload payload = packet.payload();
        StreamCodec<FriendlyByteBuf, CustomPacketPayload> codec = PayloadChannel.codec(payload.type().id());
        if (codec == null) {
            delegate.encode(buffer, packet);
            return;
        }
        buffer.writeResourceLocation(payload.type().id());
        codec.encode(buffer, payload);
    }
}
