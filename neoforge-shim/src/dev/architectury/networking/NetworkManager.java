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

import dev.architectury.utils.Env;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Architectury network manager: per-side payload/buffer receiver registry and outbound dispatch.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.networking.NetworkManager}. Receivers
 * are kept in a side-keyed registry; outbound sends delegate to the existing Forge-family
 * {@link PacketDistributor} (real connection when a recipient/connection is present, guarded
 * otherwise). The inbound bridge that feeds Forge-family payloads into these receivers is not wired
 * in this slice (listed residual in the W2-2 evidence doc); the receiver registry, can-receive
 * predicates and the probe-side dispatch hook are exercised by the kernel self-test.</p>
 */
public final class NetworkManager {

    private NetworkManager() {
    }

    /** Network direction Architectury exposes to receivers. */
    public enum Side {
        /** Server -> client. */
        S2C,
        /** Client -> server. */
        C2S
    }

    /** Receiver for a decoded payload / buffer. */
    public interface NetworkReceiver<T> {

        /** Called when a payload arrives on the matching side. */
        void receive(T payload, PacketContext context);
    }

    /** Per-arrival context handed to a {@link NetworkReceiver}. */
    public interface PacketContext {

        /** Sender player; {@code null} when the arrival side has no player attached. */
        Player getPlayer();

        /** Queue a runnable onto the game/main thread. */
        void queue(Runnable runnable);

        /** Physical environment this arrival occurred on. */
        Env getEnvironment();

        /** Registry access captured at arrival. */
        RegistryAccess registryAccess();

        /** NeoForge distribution side derived from the environment. */
        default Dist getEnv() {
            return getEnvironment() == Env.CLIENT ? Dist.CLIENT : Dist.DEDICATED_SERVER;
        }
    }

    /** Internal buffer payload carrying the Architectury packet id and raw buffer outbound. */
    private record BufferPayload(ResourceLocation id, FriendlyByteBuf buffer)
            implements CustomPacketPayload {

        private static final ConcurrentHashMap<ResourceLocation, Type<BufferPayload>> TYPES =
                new ConcurrentHashMap<>();

        @Override
        public Type<BufferPayload> type() {
            return TYPES.computeIfAbsent(id, Type::new);
        }
    }

    private static final Map<Side, Map<ResourceLocation, NetworkReceiver<RegistryFriendlyByteBuf>>> BUFFER_RECEIVERS =
            new ConcurrentHashMap<>();
    private static final Map<Side, Map<CustomPacketPayload.Type<?>, NetworkReceiver<?>>> PAYLOAD_RECEIVERS =
            new ConcurrentHashMap<>();

    // ------------------------------------------------------------ registration

    /** Register a raw-buffer receiver for the given side and packet id. */
    public static void registerReceiver(Side side, ResourceLocation id,
                                        NetworkReceiver<RegistryFriendlyByteBuf> receiver) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(id, "id");
        if (receiver == null) {
            return;
        }
        BUFFER_RECEIVERS.computeIfAbsent(side, k -> new ConcurrentHashMap<>()).put(id, receiver);
    }

    /** Register a typed payload receiver for the given side and payload type. */
    public static <T extends CustomPacketPayload> void registerReceiver(Side side,
                                                                         CustomPacketPayload.Type<T> type,
                                                                         StreamCodec<RegistryFriendlyByteBuf, T> codec,
                                                                         NetworkReceiver<T> receiver) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(type, "type");
        // codec is retained for API parity; the receiver registry keys on the payload type id.
        if (receiver == null) {
            return;
        }
        PAYLOAD_RECEIVERS.computeIfAbsent(side, k -> new ConcurrentHashMap<>()).put(type, receiver);
    }

    /** Reserve an S2C payload type id (shape hook; payload codec bridging is a residual). */
    public static void registerS2CPayloadType(ResourceLocation id) {
        // No-op in this slice: type id reservation is a metadata hook.
    }

    /** Register an S2C payload type with its codec (shape hook; inbound dispatch is a residual). */
    public static <T extends CustomPacketPayload> void registerS2CPayloadType(
            CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        // No-op in this slice: codec retained for parity; inbound dispatch not wired yet.
    }

    // ------------------------------------------------------------ outbound dispatch

    /** Send a raw buffer to one player over the live connection (no-op without a connection). */
    public static void sendToPlayer(ServerPlayer player, ResourceLocation id, FriendlyByteBuf buf) {
        if (player == null || player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new BufferPayload(id, buf));
    }

    /** Send a raw buffer to every listed player. */
    public static void sendToPlayers(Iterable<ServerPlayer> players, ResourceLocation id,
                                     FriendlyByteBuf buf) {
        if (players == null) {
            return;
        }
        for (ServerPlayer player : players) {
            sendToPlayer(player, id, buf);
        }
    }

    /** Send a raw buffer to the server over the live connection (no-op without a connection). */
    public static void sendToServer(ResourceLocation id, FriendlyByteBuf buf) {
        PacketDistributor.sendToServer(new BufferPayload(id, buf));
    }

    /** Send a typed payload to one player over the live connection. */
    public static <T extends CustomPacketPayload> void sendToPlayer(ServerPlayer player, T payload) {
        if (player != null && player.connection != null) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Send a typed payload to every listed player. */
    public static <T extends CustomPacketPayload> void sendToPlayers(Iterable<ServerPlayer> players, T payload) {
        if (players == null) {
            return;
        }
        for (ServerPlayer player : players) {
            sendToPlayer(player, payload);
        }
    }

    /** Send a typed payload to the server over the live connection. */
    public static <T extends CustomPacketPayload> void sendToServer(T payload) {
        PacketDistributor.sendToServer(payload);
    }

    // ------------------------------------------------------------ can-receive

    /** Whether a C2S receiver is registered for the given packet id. */
    public static boolean canServerReceive(ResourceLocation id) {
        return receiverFor(Side.C2S, id) != null;
    }

    /** Whether an S2C receiver is registered for the given packet id. */
    public static boolean canPlayerReceive(ServerPlayer player, ResourceLocation id) {
        return receiverFor(Side.S2C, id) != null;
    }

    /** Whether a C2S receiver is registered for the given payload type. */
    public static boolean canServerReceive(CustomPacketPayload.Type<?> type) {
        return payloadReceiverFor(Side.C2S, type) != null;
    }

    /** Whether an S2C receiver is registered for the given payload type. */
    public static boolean canPlayerReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return payloadReceiverFor(Side.S2C, type) != null;
    }

    // ------------------------------------------------------------ side helpers

    /** Server -> client side. */
    public static Side s2c() {
        return Side.S2C;
    }

    /** Client -> server side. */
    public static Side c2s() {
        return Side.C2S;
    }

    /** Server -> client side (named overload). */
    public static Side serverToClient() {
        return Side.S2C;
    }

    /** Client -> server side (named overload). */
    public static Side clientToServer() {
        return Side.C2S;
    }

    // ------------------------------------------------------------ packet wrapping

    /** Wrap the raw buffer in the vanilla custom-payload packet for the given side (no send). */
    public static Packet<?> toPacket(Side side, ResourceLocation id, FriendlyByteBuf buf) {
        CustomPacketPayload payload = new BufferPayload(id, buf);
        return side == Side.S2C
                ? new ClientboundCustomPayloadPacket(payload)
                : new ServerboundCustomPayloadPacket(payload);
    }

    /** Single-element packet list wrapper over {@link #toPacket(Side, ResourceLocation, FriendlyByteBuf)}. */
    public static java.util.List<Packet<?>> toPackets(Side side, ResourceLocation id, FriendlyByteBuf buf) {
        return java.util.List.of(toPacket(side, id, buf));
    }

    // ------------------------------------------------------------ internal lookup

    private static NetworkReceiver<RegistryFriendlyByteBuf> receiverFor(Side side, ResourceLocation id) {
        Map<ResourceLocation, NetworkReceiver<RegistryFriendlyByteBuf>> byId = BUFFER_RECEIVERS.get(side);
        return byId == null ? null : byId.get(id);
    }

    private static NetworkReceiver<?> payloadReceiverFor(Side side, CustomPacketPayload.Type<?> type) {
        Map<CustomPacketPayload.Type<?>, NetworkReceiver<?>> byType = PAYLOAD_RECEIVERS.get(side);
        return byType == null ? null : byType.get(type);
    }

    /** Probe/bridge hook: the raw-buffer receiver registered for a side and id, if any. */
    public static NetworkReceiver<RegistryFriendlyByteBuf> bufferReceiver(Side side, ResourceLocation id) {
        return receiverFor(side, id);
    }

    /** Probe/bridge hook: the payload receiver registered for a side and type, if any. */
    public static NetworkReceiver<?> payloadReceiver(Side side, CustomPacketPayload.Type<?> type) {
        return payloadReceiverFor(side, type);
    }
}
