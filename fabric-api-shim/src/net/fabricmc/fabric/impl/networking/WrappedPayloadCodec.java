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
