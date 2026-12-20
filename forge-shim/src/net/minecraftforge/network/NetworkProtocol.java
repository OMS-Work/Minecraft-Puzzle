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
package net.minecraftforge.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;

/**
 * Forge 1.21.1 {@code NetworkProtocol}（协议阶段形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.NetworkProtocol}：静态阶段常量
 * {@link #PLAY} / {@link #LOGIN} / {@link #CONFIGURATION}，包装对应的 vanilla
 * {@link ConnectionProtocol}。{@link #buildPacket} 按方向把载荷包成 vanilla custom-payload
 * packet：{@link PacketFlow#CLIENTBOUND} → {@link ClientboundCustomPayloadPacket}，
 * {@link PacketFlow#SERVERBOUND} → {@link ServerboundCustomPayloadPacket}。</p>
 */
public final class NetworkProtocol<B extends FriendlyByteBuf> {

    /** Play stage, using the registry-aware byte buffer. */
    public static final NetworkProtocol<RegistryFriendlyByteBuf> PLAY =
            new NetworkProtocol<>(ConnectionProtocol.PLAY);

    /** Login stage. */
    public static final NetworkProtocol<FriendlyByteBuf> LOGIN =
            new NetworkProtocol<>(ConnectionProtocol.LOGIN);

    /** Configuration stage. */
    public static final NetworkProtocol<FriendlyByteBuf> CONFIGURATION =
            new NetworkProtocol<>(ConnectionProtocol.CONFIGURATION);

    private final ConnectionProtocol protocol;

    private NetworkProtocol(ConnectionProtocol protocol) {
        this.protocol = protocol;
    }

    /** The vanilla connection protocol this stage maps to. */
    public ConnectionProtocol toVanilla() {
        return protocol;
    }

    /**
     * Wrap a channel message in the vanilla custom-payload packet for the given flow.
     *
     * @param flow    packet direction the packet travels on
     * @param channel channel the message belongs to (shape parity; encoding is resolved per payload
     *                type on the receiving side)
     * @param message message payload
     * @param <T>     packet listener type
     * @param <MSG>   payload type
     * @return vanilla custom-payload packet ready to send
     * @throws IllegalArgumentException if the message is not a {@link CustomPacketPayload}
     */
    public <T extends PacketListener, MSG> Packet<T> buildPacket(
            PacketFlow flow, Channel<MSG> channel, MSG message) {
        if (!(message instanceof CustomPacketPayload payload)) {
            throw new IllegalArgumentException(
                    "payload channel message must be a CustomPacketPayload: "
                            + (message == null ? "null" : message.getClass().getName()));
        }
        return wrap(flow, payload);
    }

    /**
     * Wrap a payload assembled through a buffer writer in the vanilla custom-payload packet.
     *
     * <p>Honest limitation: the written bytes are held in an internal raw payload; the matching
     * receive-side codec must be registered separately for a real connection round-trip. This
     * overload mirrors the upstream signature for shape parity.</p>
     *
     * @param flow      packet direction the packet travels on
     * @param payloadId registry key of the assembled payload
     * @param writer    buffer writer producing the payload bytes
     * @param <T>       packet listener type
     * @return vanilla custom-payload packet ready to send
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends PacketListener> Packet<T> buildPacket(
            PacketFlow flow, ResourceLocation payloadId, Consumer<B> writer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ((Consumer) writer).accept(buf);
        return wrap(flow, new RawPayload(payloadId, buf));
    }

    @SuppressWarnings("unchecked")
    private static <T extends PacketListener> Packet<T> wrap(PacketFlow flow, CustomPacketPayload payload) {
        if (flow == PacketFlow.CLIENTBOUND) {
            return (Packet<T>) new ClientboundCustomPayloadPacket(payload);
        }
        return (Packet<T>) new ServerboundCustomPayloadPacket(payload);
    }

    @Override
    public String toString() {
        return protocol.toString();
    }

    /**
     * Internal payload holding raw bytes assembled by a {@code Consumer<B>} writer. Not part of
     * the public Forge API; receive-side decoding still needs a registered stream codec.
     */
    private record RawPayload(ResourceLocation id, FriendlyByteBuf data) implements CustomPacketPayload {

        private static final java.util.Map<ResourceLocation, Type<RawPayload>> TYPE_CACHE =
                new java.util.concurrent.ConcurrentHashMap<>();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE_CACHE.computeIfAbsent(id, Type::new);
        }
    }
}
