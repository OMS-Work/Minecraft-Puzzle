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
package net.minecraftforge.network.payload;

import io.netty.util.Attribute;
import io.netty.util.AttributeKey;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.simple.handler.SimplePacket;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * One registered payload on a {@code PayloadChannelShim} (shim-internal record).
 *
 * <p>Stores the payload type, its stream codec, the inbound handler and the packet flow it was
 * registered on. For the handler-protocol path the {@link #contextKey} identifies the
 * {@code AttributeKey<CTX>} bound to the stage; the payload itself must implement
 * {@link SimplePacket} and its {@code handle(CTX, Context)} is invoked on dispatch. The
 * {@link #mainThread} flag records whether the entry was registered through {@code addMain},
 * so the channel can route main-thread handlers through the attached main-thread dispatcher while
 * network-thread handlers run inline on the inbound thread.</p>
 *
 * @param <BUF> buffer type carried by the codec
 * @param <MSG> concrete payload type
 */
public record PayloadEntry<BUF extends FriendlyByteBuf, MSG extends CustomPacketPayload>(
        CustomPacketPayload.Type<MSG> type,
        StreamCodec<BUF, MSG> codec,
        BiConsumer<MSG, CustomPayloadEvent.Context> consumer,
        PacketFlow flow,
        boolean mainThread,
        AttributeKey<?> contextKey,
        Map<AttributeKey<?>, Object> attributeFallback) {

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
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void dispatch(CustomPacketPayload payload, CustomPayloadEvent.Context context) {
        MSG msg = (MSG) payload;
        if (contextKey != null && msg instanceof SimplePacket simplePacket) {
            Object ctx = resolveContext(context, contextKey);
            simplePacket.handle(ctx, context);
            return;
        }
        if (consumer != null) {
            consumer.accept(msg, context);
        }
    }

    /** Resolve the connection-bound context value: channel attribute first, connection map fallback. */
    private Object resolveContext(CustomPayloadEvent.Context context, AttributeKey<?> key) {
        if (context != null) {
            Attribute<?> attr = context.attr(key);
            if (attr != null && attr.get() != null) {
                return attr.get();
            }
        }
        return attributeFallback == null ? null : attributeFallback.get(key);
    }
}
