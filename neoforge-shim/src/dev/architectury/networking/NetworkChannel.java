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
package dev.architectury.networking;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Architectury named network channel: per-message codec registration and outbound dispatch.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.networking.NetworkChannel}. Messages
 * are registered with an encoder, a decoder and an inbound consumer; sends encode the message and
 * hand the buffer to the {@link NetworkManager}. The inbound bridge from the Forge-family payload
 * connection is not wired in this slice (listed residual); the codec registry, encode/decode
 * roundtrip and can-receive predicates are exercised by the kernel self-test.</p>
 */
public final class NetworkChannel {

    /** Registered message codec and consumer for one message type. */
    record MessageInfo<T>(ResourceLocation packetId,
                           BiConsumer<T, FriendlyByteBuf> encoder,
                           Function<FriendlyByteBuf, T> decoder,
                           BiConsumer<T, Supplier<NetworkManager.PacketContext>> messageConsumer) {
    }

    private final ResourceLocation id;
    private final Map<Class<?>, MessageInfo<?>> messages = new ConcurrentHashMap<>();

    private NetworkChannel(ResourceLocation id) {
        this.id = id;
    }

    /** Create a channel for the given channel id. */
    public static NetworkChannel create(ResourceLocation id) {
        Objects.requireNonNull(id, "id");
        return new NetworkChannel(id);
    }

    /**
     * Register a message type on this channel.
     *
     * @param type           message class
     * @param encoder        writes the message into a buffer
     * @param decoder        reads a message back out of a buffer
     * @param messageConsumer inbound consumer: message plus a packet-context supplier
     */
    public <T> void register(Class<T> type,
                             BiConsumer<T, FriendlyByteBuf> encoder,
                             Function<FriendlyByteBuf, T> decoder,
                             BiConsumer<T, Supplier<NetworkManager.PacketContext>> messageConsumer) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(encoder, "encoder");
        Objects.requireNonNull(decoder, "decoder");
        Objects.requireNonNull(messageConsumer, "messageConsumer");
        String packetPath = id.getPath() + "/" + Integer.toHexString(type.getName().hashCode());
        ResourceLocation packetId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), packetPath);
        messages.put(type, new MessageInfo<>(packetId, encoder, decoder, messageConsumer));
    }

    /** Wrap the message in the vanilla packet for the given side (no send). */
    public <T> Packet<?> toPacket(NetworkManager.Side side, T message, RegistryAccess registryAccess) {
        MessageInfo<T> info = info(message.getClass());
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        info.encoder().accept(message, buf);
        return NetworkManager.toPacket(side, info.packetId(), buf);
    }

    /** Encode and send the message to one player over the live connection. */
    public <T> void sendToPlayer(ServerPlayer player, T message) {
        MessageInfo<T> info = info(message.getClass());
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        info.encoder().accept(message, buf);
        NetworkManager.sendToPlayer(player, info.packetId(), buf);
    }

    /** Encode and send the message to every listed player. */
    public <T> void sendToPlayers(Iterable<ServerPlayer> players, T message) {
        MessageInfo<T> info = info(message.getClass());
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        info.encoder().accept(message, buf);
        NetworkManager.sendToPlayers(players, info.packetId(), buf);
    }

    /** Encode and send the message to the server over the live connection. */
    public <T> void sendToServer(T message) {
        MessageInfo<T> info = info(message.getClass());
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        info.encoder().accept(message, buf);
        NetworkManager.sendToServer(info.packetId(), buf);
    }

    /** Whether a C2S receiver is registered for the message type. */
    public <T> boolean canServerReceive(Class<T> type) {
        MessageInfo<T> info = info(type);
        return info != null && NetworkManager.canServerReceive(info.packetId());
    }

    /** Whether an S2C receiver is registered for the message type. */
    public <T> boolean canPlayerReceive(ServerPlayer player, Class<T> type) {
        MessageInfo<T> info = info(type);
        return info != null && NetworkManager.canPlayerReceive(player, info.packetId());
    }

    /** Stable string hash used by Architectury's packet id derivation. */
    public static long hashCodeString(String value) {
        return value == null ? 0L : value.hashCode();
    }

    @SuppressWarnings("unchecked")
    private <T> MessageInfo<T> info(Class<?> type) {
        return (MessageInfo<T>) messages.get(type);
    }

    /**
     * Probe/bridge hook: decode and dispatch one inbound buffer to the registered consumers.
     * The caller supplies the packet context; real-connection inbound routing is a listed residual.
     */
    @SuppressWarnings("unchecked")
    public <T> void dispatchForProbe(RegistryFriendlyByteBuf buf,
                                      Supplier<NetworkManager.PacketContext> contextSupplier) {
        for (MessageInfo<?> raw : messages.values()) {
            MessageInfo<T> info = (MessageInfo<T>) raw;
            T message = info.decoder().apply(buf);
            info.messageConsumer().accept(message, contextSupplier);
        }
    }
}
