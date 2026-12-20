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
package dev.puzzle.platform.forge.family.attachment;

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.NetworkTransport;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 附件数据同步服务（阶段 E 补齐）。
 *
 * <p>在家族 {@link ChannelService} 频道 {@code puzzle:attachment} 上登记
 * {@link AttachmentSyncMessage}：编码器把 owner 标识 / 附件键 / 载荷写入中性缓冲，
 * 解码器还原消息，接收端处理器把载荷经 {@link AttachmentService#importExport(Object, Map)}
 * 应用到目标 owner。</p>
 *
 * <p>传输路径：默认保留既有同 JVM loopback 队列往返；调用 {@link #attachTransport} 给某一侧
 * 挂上 {@link NetworkTransport}（跨进程 TCP {@code SocketTransport}，后续 F 线桥接到真实 MC
 * Netty 连接后自然走真实连接）后，该侧出站消息经所挂传输成帧送出，入站帧由传输回灌。
 * 未挂传输的一侧仍退化为 loopback。本服务只消费家族网络契约，不修改 {@code family.network}
 * 包。</p>
 *
 * <p><b>诚实限制</b>：跨进程传输目前为独立进程间真实 TCP 字节往返，尚未接入 Minecraft
 * 客户端/服务端 Netty 通道；处理器运行在套接字读取线程，主线程切回未做；方向仅记录进
 * 消息上下文，不做客户端/服务端分侧派发之外的收件人路由。</p>
 */
public final class AttachmentSyncService {

    /** Channel id for attachment sync messages (Forge {@code ResourceLocation} string form). */
    public static final String CHANNEL_ID = "puzzle:attachment";

    /** Protocol version advertised on the attachment sync channel. */
    public static final String PROTOCOL_VERSION = "1";

    /** Legacy in-JVM loopback channel (kept for the existing self-test and un-transported paths). */
    private static final ChannelService LOOPBACK =
            ChannelService.channel(CHANNEL_ID, PROTOCOL_VERSION);

    /** Side-aware endpoints, created on demand when a transport is attached for that side. */
    private static final Map<LogicalSide, ChannelService> ENDPOINTS = new ConcurrentHashMap<>();

    /** Transports attached per side; absent means that side falls back to the loopback channel. */
    private static final Map<LogicalSide, NetworkTransport> TRANSPORTS = new ConcurrentHashMap<>();

    /** owner ref → owner; assignment is stable for the lifetime of this service. */
    private static final Map<String, Object> OWNERS = new ConcurrentHashMap<>();
    private static final Map<Object, String> OWNER_REFS = new ConcurrentHashMap<>();
    private static final AtomicInteger OWNER_SEQUENCE = new AtomicInteger();

    private static final AtomicInteger SENT = new AtomicInteger();
    private static final AtomicInteger APPLIED = new AtomicInteger();

    /** Last inbound owner reference that had no registered owner (diagnostics / tests). */
    private static volatile String lastUnknownRef;

    private static volatile boolean messagesRegistered;

    private AttachmentSyncService() {
    }

    /** The legacy loopback channel backing attachment sync messages. */
    public static ChannelService channel() {
        return LOOPBACK;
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
        registerOn(channel, new MessageCodec());
        channel.attachTransport(transport);
        TRANSPORTS.put(side, transport);
        registerMessages();
    }

    /** Whether a transport is attached for {@code side}. */
    public static boolean hasTransport(LogicalSide side) {
        return side != null && TRANSPORTS.containsKey(side);
    }

    /**
     * Register an owner and return its stable neutral reference. Re-registering the same owner
     * returns the previously assigned reference.
     */
    public static String registerOwner(Object owner) {
        Objects.requireNonNull(owner, "owner");
        String existing = OWNER_REFS.get(owner);
        if (existing != null) {
            return existing;
        }
        String ref = "owner:" + OWNER_SEQUENCE.incrementAndGet();
        OWNERS.put(ref, owner);
        OWNER_REFS.put(owner, ref);
        return ref;
    }

    /**
     * Register an owner under a caller-chosen stable reference (used by the cross-process round
     * trip so the remote endpoint knows the reference ahead of the first message).
     */
    public static String registerOwner(Object owner, String stableRef) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(stableRef, "stableRef");
        String existing = OWNER_REFS.get(owner);
        if (existing != null) {
            return existing;
        }
        OWNERS.put(stableRef, owner);
        OWNER_REFS.put(owner, stableRef);
        return stableRef;
    }

    /** Resolve the owner previously registered under {@code ref}, or {@code null} when unknown. */
    public static Object owner(String ref) {
        return ref == null ? null : OWNERS.get(ref);
    }

    /** Number of owners registered for attachment sync. */
    public static int ownerCount() {
        return OWNERS.size();
    }

    /** Last inbound owner reference with no registered owner (diagnostics / tests). */
    public static String lastUnknownOwnerRef() {
        return lastUnknownRef;
    }

    /**
     * Register the {@link AttachmentSyncMessage} codec and apply handler on the loopback channel
     * and every side endpoint. Idempotent: a second call is a no-op.
     */
    public static void registerMessages() {
        if (messagesRegistered) {
            return;
        }
        synchronized (LOOPBACK) {
            if (messagesRegistered) {
                return;
            }
            registerOn(LOOPBACK, new MessageCodec());
            messagesRegistered = true;
        }
    }

    private static void registerOn(ChannelService channel, MessageCodec codec) {
        channel.registerMessage(0, AttachmentSyncMessage.class,
                codec::encode, codec::decode, (message, context) -> apply(message));
    }

    /**
     * Send an attachment payload for {@code owner}. When a transport is attached for the current
     * side, the message goes through that transport; otherwise it falls back to the loopback
     * channel and drains before this method returns.
     *
     * @param owner   target owner (registered implicitly)
     * @param key     attachment key
     * @param payload neutral serializable payload (string form on the wire)
     */
    public static void sendAttach(Object owner, String key, Object payload) {
        registerMessages();
        String ref = registerOwner(owner);
        String wire = payload == null ? "" : String.valueOf(payload);
        LogicalSide side = resolveSide();
        if (side == null && TRANSPORTS.size() == 1) {
            // No explicit side property: fall back to the single endpoint that has a transport.
            side = TRANSPORTS.keySet().iterator().next();
        }
        ChannelService channel = side != null && TRANSPORTS.containsKey(side)
                ? endpoint(side) : LOOPBACK;
        channel.sendToServer(new AttachmentSyncMessage(ref, key, wire));
        SENT.incrementAndGet();
    }

    /**
     * Receive-side application: restore the message payload onto the registered target owner.
     *
     * @return {@code true} when the owner was known and the payload applied; {@code false} when
     *         the reference is unknown (no target to attach to in this loopback instance)
     */
    public static boolean apply(AttachmentSyncMessage message) {
        Object owner = OWNERS.get(message.ownerRef());
        if (owner == null) {
            lastUnknownRef = message.ownerRef();
            return false;
        }
        lastUnknownRef = null;
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put(message.key(), message.payload());
        AttachmentService.global().importExport(owner, snapshot);
        APPLIED.incrementAndGet();
        return true;
    }

    /** Number of sync messages sent. */
    public static int sentCount() {
        return SENT.get();
    }

    /** Number of sync messages applied to a known owner. */
    public static int appliedCount() {
        return APPLIED.get();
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

    /** Shared message codec: owner ref / key / payload strings on the wire. */
    private static final class MessageCodec {

        private MessageCodec() {
        }

        private void encode(AttachmentSyncMessage message,
                            dev.puzzle.platform.forge.family.network.PacketBuffer buffer) {
            buffer.writeString(message.ownerRef());
            buffer.writeString(message.key());
            buffer.writeString(message.payload());
        }

        private AttachmentSyncMessage decode(dev.puzzle.platform.forge.family.network.PacketBuffer buffer) {
            return new AttachmentSyncMessage(
                    buffer.readString(), buffer.readString(), buffer.readString());
        }
    }
}
