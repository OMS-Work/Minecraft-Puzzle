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
package net.minecraftforge.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.function.BiConsumer;

/**
 * One registered payload on a {@code PayloadChannelShim} (shim-internal record).
 *
 * <p>Stores the payload type, its stream codec, the inbound handler and the packet flow it was
 * registered on. The handler second parameter is a {@link CustomPayloadEvent.Context}, matching the
 * Forge 1.21.1 {@code PayloadFlow.add} signature.</p>
 *
 * @param <BUF> buffer type carried by the codec
 * @param <MSG> concrete payload type
 */
public record PayloadEntry<BUF extends FriendlyByteBuf, MSG extends CustomPacketPayload>(
        CustomPacketPayload.Type<MSG> type,
        StreamCodec<BUF, MSG> codec,
        BiConsumer<MSG, CustomPayloadEvent.Context> consumer,
        PacketFlow flow) {

    /** Registry id of the payload type (inbound bridge lookup key). */
    public ResourceLocation typeId() {
        return type.id();
    }

    /** Encode the payload with this entry's codec. */
    @SuppressWarnings("unchecked")
    public void encode(FriendlyByteBuf buf, CustomPacketPayload payload) {
        codec.encode((BUF) buf, (MSG) payload);
    }

    /** Invoke the registered handler with the decoded payload and its context. */
    @SuppressWarnings("unchecked")
    public void dispatch(CustomPacketPayload payload, CustomPayloadEvent.Context context) {
        consumer.accept((MSG) payload, context);
    }
}
