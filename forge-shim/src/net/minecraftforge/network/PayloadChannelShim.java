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
package net.minecraftforge.network;

import dev.puzzle.platform.forge.family.network.InboundDispatcher;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.payload.PayloadEntry;
import net.minecraftforge.network.payload.PayloadFlow;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge 1.21.1 新式载荷通道的具体实现（shim 层，对应上游 {@code PayloadChannel}）。
 *
 * <p>内部按载荷类型 id（{@link CustomPacketPayload.Type#id()}）登记 {@link PayloadEntry}；
 * 真实连接入站由 {@link ForgePayloadBridge} 按类型 id 定位到本通道，构造
 * {@link CustomPayloadEvent.Context} 后交给登记的处理器。出站由 {@link Channel#send} /
 * {@link Channel#reply} 把载荷包成 vanilla custom-payload packet。</p>
 *
 * <p>线程派发：{@code addMain} 登记的主四线处理器经所挂 {@link InboundDispatcher}
 * （默认 {@link RealConnectionDispatcher}）排队到主线程；普通 {@code add} 处理器在
 * 入站线程内联执行。跨端频道列表握手：{@link #REMOTE_PRESENT} 记录每条连接上对端公布的
 * 频道与版本，{@link #isRemotePresent(Connection)} 据此判定；{@link Channel.VersionTest}
 * 谓词在 {@link #acceptsRemote} 中参与版本/缺失状态判定。</p>
 *
 * <p>与家族内核 {@code ChannelService} 的关系：本通道沿用 NeoForge 载荷桥接的既有模式，在 shim
 * 层维护类型→处理器映射；家族内核保持平台中性，不引用 Forge/原版载荷类型。整数 id 的旧式
 * {@link SimpleChannel} 流量仍走 {@code ChannelService}。</p>
 */
final class PayloadChannelShim extends Channel<CustomPacketPayload> {

    /** Type id -> channel owning that payload (real-connection bridge lookup). */
    private static final Map<ResourceLocation, PayloadChannelShim> BY_TYPE = new ConcurrentHashMap<>();

    /** Per-connection remote-advertised channel list (channel id -> advertised protocol version). */
    private static final Map<Connection, Map<ResourceLocation, Integer>> REMOTE_PRESENT =
            new ConcurrentHashMap<>();

    private final boolean optional;
    private final Channel.VersionTest clientAccepted;
    private final Channel.VersionTest serverAccepted;
    private final Map<ResourceLocation, PayloadEntry<?, ?>> payloads = new ConcurrentHashMap<>();

    /** Main-thread dispatcher for {@code addMain} entries; defaults to the real-connection scheduler. */
    private volatile InboundDispatcher dispatcher = RealConnectionDispatcher.INSTANCE;

    /** Selftest-only dispatcher override; {@code null} keeps the per-channel default. */
    private static volatile InboundDispatcher testDispatcher;

    /** Selftest hook: replace the main-thread dispatcher for the payload channels. */
    static void setTestDispatcher(InboundDispatcher inboundDispatcher) {
        testDispatcher = inboundDispatcher;
    }

    PayloadChannelShim(ResourceLocation name, int protocolVersion, boolean optional,
                       Channel.VersionTest clientAccepted, Channel.VersionTest serverAccepted) {
        super(name, protocolVersion);
        this.optional = optional;
        this.clientAccepted = clientAccepted;
        this.serverAccepted = serverAccepted;
    }

    /** Register one payload entry under its type id. */
    void register(PayloadEntry<?, ?> entry) {
        payloads.put(entry.typeId(), entry);
        BY_TYPE.put(entry.typeId(), this);
    }

    /** Find the channel owning the given payload type id, if any. */
    static PayloadChannelShim byType(ResourceLocation typeId) {
        return typeId == null ? null : BY_TYPE.get(typeId);
    }

    /** Whether this channel may be absent on the remote side. */
    boolean isOptional() {
        return optional;
    }

    /** Version test advertised by the client side. */
    Channel.VersionTest clientAccepted() {
        return clientAccepted;
    }

    /** Version test advertised by the server side. */
    Channel.VersionTest serverAccepted() {
        return serverAccepted;
    }

    /** Replace the main-thread dispatcher (test hook; real path keeps the default instance). */
    void setInboundDispatcher(InboundDispatcher inboundDispatcher) {
        if (inboundDispatcher != null) {
            this.dispatcher = inboundDispatcher;
        }
    }

    /** Registered payload type ids (diagnostics / selftest snapshot). */
    Set<ResourceLocation> payloadTypeIds() {
        return Set.copyOf(payloads.keySet());
    }

    /** Number of registered payload types. */
    int payloadCount() {
        return payloads.size();
    }

    /** Whether the entry under the given type id was registered through {@code addMain}. */
    boolean isMainThreadHandler(ResourceLocation typeId) {
        PayloadEntry<?, ?> entry = payloads.get(typeId);
        return entry != null && entry.mainThread();
    }

    /** Resolve the registered entry under the given type id (selftest inspection). */
    PayloadEntry<?, ?> entryFor(ResourceLocation typeId) {
        return payloads.get(typeId);
    }

    /** Active main-thread dispatcher: selftest override wins, otherwise the per-channel default. */
    private InboundDispatcher activeDispatcher() {
        return testDispatcher != null ? testDispatcher : dispatcher;
    }

    /** Record that the remote endpoint on this connection advertises the given channel/version. */
    static void recordRemote(Connection connection, ResourceLocation channel, int version) {
        if (connection == null || channel == null) {
            return;
        }
        REMOTE_PRESENT.computeIfAbsent(connection, key -> new ConcurrentHashMap<>())
                .put(channel, version);
    }

    /** Whether the remote endpoint listed this channel on the given connection. */
    private static boolean remoteKnown(Connection connection, ResourceLocation channel) {
        Map<ResourceLocation, Integer> remote = REMOTE_PRESENT.get(connection);
        return remote != null && remote.containsKey(channel);
    }

    /** Advertised version the remote presented for this channel, or {@code null} when not listed. */
    private Integer remoteVersion(Connection connection) {
        Map<ResourceLocation, Integer> remote = REMOTE_PRESENT.get(connection);
        return remote == null ? null : remote.get(name);
    }

    @Override
    public boolean isRemotePresent(Connection connection) {
        if (connection == null) {
            return false;
        }
        Map<ResourceLocation, Integer> remote = REMOTE_PRESENT.get(connection);
        // No recorded remote list yet: preserve the historical non-null fallback.
        if (remote == null) {
            return true;
        }
        return remote.containsKey(name);
    }

    /**
     * Evaluate the channel's {@link Channel.VersionTest} against a handshake from the arrived side.
     *
     * @param arrived       direction the handshake payload arrived on
     * @param connection    live connection carrying the remote channel list
     * @param remoteVersion protocol version advertised by the remote
     * @return {@code true} when the version test accepts the remote channel state
     */
    boolean acceptsRemote(NetworkDirection arrived, Connection connection, int remoteVersion) {
        Channel.VersionTest test = arrived == NetworkDirection.SERVER_TO_CLIENT
                ? clientAccepted : serverAccepted;
        if (test == null) {
            return true;
        }
        Channel.VersionTest.Status status = remoteKnown(connection, name)
                ? Channel.VersionTest.Status.PRESENT
                : Channel.VersionTest.Status.MISSING;
        return test.accepts(status, remoteVersion);
    }

    /**
     * Dispatch an already decoded inbound payload to its registered handler.
     *
     * <p>{@code addMain} entries are queued through the attached main-thread dispatcher; plain
     * {@code add} entries run inline on the inbound thread.</p>
     *
     * @param payload decoded payload arriving over the real connection
     * @param context context captured by the inbound bridge (connection / sender / side)
     * @return {@code true} when a handler ran
     */
    boolean dispatch(CustomPacketPayload payload, CustomPayloadEvent.Context context) {
        if (payload == null || payload.type() == null) {
            return false;
        }
        PayloadEntry<?, ?> entry = payloads.get(payload.type().id());
        if (entry == null) {
            return false;
        }
        Runnable task = () -> entry.dispatch(payload, context);
        if (entry.mainThread()) {
            activeDispatcher().enqueue(task);
        } else {
            task.run();
        }
        return true;
    }

    @Override
    public void encode(FriendlyByteBuf buf, CustomPacketPayload message) {
        if (message == null || message.type() == null) {
            return;
        }
        PayloadEntry<?, ?> entry = payloads.get(message.type().id());
        if (entry == null) {
            throw new IllegalArgumentException("unregistered payload type: " + message.type().id());
        }
        entry.encode(buf, message);
    }

    /**
     * Build the family-neutral context for an inbound payload on the given arrival direction.
     * Side remains unknown here; the bridge attaches the captured connection/sender through
     * {@link CustomPayloadEvent.Context#fromMessageContext}.
     */
    static MessageContext inboundContext(NetworkDirection arrived) {
        return new MessageContext(arrived, "real");
    }
}
