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
package dev.puzzle.platform.forge.family.config;

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.NetworkTransport;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * 配置档同步家族服务（阶段 G 补齐：SERVER → CLIENT 同步链路）。
 *
 * <p>在家族 {@link ChannelService} 频道 {@code puzzle:config-sync} 上登记
 * {@link ConfigSyncMessage}：编码器把 modId / 档位 / 文件名 / 字符串快照写入中性缓冲，解码器还原
 * 消息；接收侧处理器交给 shim 层注入的 {@link BiConsumer} 应用到本地规格。发送经家族频道
 * S2C 方向派发；未挂传输时退化为同 JVM loopback 队列完成「编码 → 解码 → 应用」往返。</p>
 *
 * <p><b>边界约束</b>：本服务只消费家族网络契约，不出现 {@code net.minecraft.*} /
 * {@code net.minecraftforge.*} 等平台类型；规格的具体读写由 shim 层 applicator 完成。</p>
 *
 * <p><b>诚实限制</b>：真实 Minecraft 客户端/服务端 Netty 通道桥接与按单玩家收件人路由尚未
 * 实现；跨端证据为家族 {@link NetworkTransport}（独立进程 TCP {@code SocketTransport}）或同 JVM
 * loopback 队列往返。</p>
 */
public final class ConfigSyncService {

    /** Channel id for config sync messages (Forge {@code ResourceLocation} string form). */
    public static final String CHANNEL_ID = "puzzle:config-sync";

    /** Protocol version advertised on the config-sync channel. */
    public static final String PROTOCOL_VERSION = "1";

    /** Legacy in-JVM loopback channel (kept for the existing self-test and un-transported paths). */
    private static final ChannelService CHANNEL =
            ChannelService.channel(CHANNEL_ID, PROTOCOL_VERSION);

    /** Side-aware endpoints, created on demand when a transport is attached for that side. */
    private static final Map<LogicalSide, ChannelService> ENDPOINTS = new ConcurrentHashMap<>();

    /** Transports attached per side; absent means that side falls back to the loopback channel. */
    private static final Map<LogicalSide, NetworkTransport> TRANSPORTS = new ConcurrentHashMap<>();

    /** Inbound applicator plugged by the shim layer (registry applies the snapshot). */
    private static volatile BiConsumer<ConfigSyncMessage, MessageContext> applicator;

    private static final AtomicInteger SENT = new AtomicInteger();
    private static final AtomicInteger APPLIED = new AtomicInteger();

    private static volatile boolean messagesRegistered;

    private ConfigSyncService() {
    }

    /** The family channel backing config sync messages. */
    public static ChannelService channel() {
        return CHANNEL;
    }

    /**
     * Fetch the side-aware endpoint for {@code side}, creating it on demand. Endpoints are
     * independent channels (two endpoints of the same id can coexist in one JVM).
     */
    public static ChannelService endpoint(LogicalSide side) {
        Objects.requireNonNull(side, "side");
        return ENDPOINTS.computeIfAbsent(side,
                key -> ChannelService.endpoint(CHANNEL_ID, PROTOCOL_VERSION, key));
    }

    /**
     * Attach the outbound/inbound transport for {@code side}. After attaching, messages sent on
     * this side go through the transport instead of the legacy loopback queue. The message codec
     * and apply handler are registered on the endpoint idempotently.
     *
     * @param transport outbound/inbound transport (socket TCP now; real MC Netty later)
     * @param side      logical side this endpoint runs on
     */
    public static void attachTransport(NetworkTransport transport, LogicalSide side) {
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(side, "side");
        ChannelService channel = endpoint(side);
        registerOn(channel);
        channel.attachTransport(transport);
        TRANSPORTS.put(side, transport);
        registerMessages();
    }

    /** Whether a transport is attached for {@code side}. */
    public static boolean hasTransport(LogicalSide side) {
        return side != null && TRANSPORTS.containsKey(side);
    }

    /**
     * Plug the receive-side applicator (idempotent; last call wins). The applicator applies the
     * synced snapshot to the local matching spec and announces the appropriate config event.
     */
    public static void setApplicator(BiConsumer<ConfigSyncMessage, MessageContext> handler) {
        applicator = Objects.requireNonNull(handler, "handler");
    }

    /**
     * Register the {@link ConfigSyncMessage} codec and apply handler on the legacy loopback channel.
     * Idempotent: a second call is a no-op.
     */
    public static void registerMessages() {
        if (messagesRegistered) {
            return;
        }
        synchronized (CHANNEL) {
            if (messagesRegistered) {
                return;
            }
            registerOn(CHANNEL);
            messagesRegistered = true;
        }
    }

    /** Register the message codec and inbound apply handler on the given channel. */
    private static void registerOn(ChannelService channel) {
        channel.registerMessage(0, ConfigSyncMessage.class,
                ConfigSyncService::encode,
                ConfigSyncService::decode,
                ConfigSyncService::applyInbound,
                NetworkDirection.SERVER_TO_CLIENT);
    }

    /**
     * Broadcast the given server-side config sync messages to clients over the S2C channel.
     *
     * <p>When a transport is attached for the current logical side, the message goes out that
     * transport; otherwise it falls back to the legacy loopback queue and drains before this method
     * returns.</p>
     *
     * @param messages synced config snapshots exported on the server side
     */
    public static void broadcastServerSync(List<ConfigSyncMessage> messages) {
        registerMessages();
        if (messages == null) {
            return;
        }
        LogicalSide side = resolveSide();
        ChannelService channel = side != null && TRANSPORTS.containsKey(side) ? endpoint(side) : CHANNEL;
        for (ConfigSyncMessage message : messages) {
            channel.sendToClient(message);
            SENT.incrementAndGet();
        }
    }

    /** Resolve the current logical side from the {@code puzzle.side} system property; nullable. */
    private static LogicalSide resolveSide() {
        String side = System.getProperty("puzzle.side");
        if ("client".equals(side)) {
            return LogicalSide.CLIENT;
        }
        if ("server".equals(side)) {
            return LogicalSide.SERVER;
        }
        return null;
    }

    /** Number of sync messages sent over the channel. */
    public static int sentCount() {
        return SENT.get();
    }

    /** Number of sync messages applied to a local spec. */
    public static int appliedCount() {
        return APPLIED.get();
    }

    // ------------------------------------------------------------------ codec / apply

    private static void encode(ConfigSyncMessage message,
            dev.puzzle.platform.forge.family.network.PacketBuffer buffer) {
        buffer.writeString(message.modId());
        buffer.writeString(message.type());
        buffer.writeString(message.fileName());
        Map<String, String> snapshot = message.snapshot();
        buffer.writeVarInt(snapshot.size());
        for (Map.Entry<String, String> entry : snapshot.entrySet()) {
            buffer.writeString(entry.getKey());
            buffer.writeString(entry.getValue() == null ? "" : entry.getValue());
        }
    }

    private static ConfigSyncMessage decode(
            dev.puzzle.platform.forge.family.network.PacketBuffer buffer) {
        String modId = buffer.readString();
        String type = buffer.readString();
        String fileName = buffer.readString();
        int size = buffer.readVarInt();
        Map<String, String> snapshot = ConfigSyncMessage.newSnapshot();
        for (int i = 0; i < size; i++) {
            snapshot.put(buffer.readString(), buffer.readString());
        }
        return new ConfigSyncMessage(modId, type, fileName, snapshot);
    }

    private static void applyInbound(ConfigSyncMessage message, MessageContext context) {
        BiConsumer<ConfigSyncMessage, MessageContext> handler = applicator;
        if (handler != null) {
            handler.accept(message, context);
        }
        APPLIED.incrementAndGet();
    }
}
