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
package dev.puzzle.platform.forge.family.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Forge 系共享网络频道服务（重构方案 §3.5 / §4.1 阶段 F）。
 *
 * <p>家族内核中性契约：频道按 {@code 通道标识 + 协议版本} 注册；消息以整数 id 登记编解码器与
 * 处理器；发送经同 JVM 的 loopback 队列完成「编码 → 解码 → 处理器回调」的真实往返。</p>
 *
 * <p><b>边界约束（I1 精神外延，ADR-0003 §2.2）</b>：本包源码不出现
 * {@code net.minecraft.*} / {@code net.minecraftforge.*} / {@code net.neoforged.*} /
 * {@code net.fabricmc.*} 编译期依赖，不调用 {@code defineClass}。{@code SimpleChannel} /
 * payload registrar / 平台缓冲的桥接在 shim 层完成。</p>
 *
 * <p><b>诚实限制</b>：当前派发只走同 JVM loopback 队列，<strong>不</strong>建立真实跨进程
 * socket；方向仅记录进 {@link MessageContext}，不做客户端/服务端分侧派发。真实网络接入在后续
 * 波次由 shim 层接平台连接与线程调度。</p>
 */
public final class ChannelService {

    /** Maximum message id in the 1.21.1 SimpleChannel protocol byte range. */
    public static final int MAX_MESSAGE_ID = 255;

    private record DispatchTask(Object message, NetworkDirection direction) {
    }

    private record MessageEntry<MSG>(int id,
                                    Class<MSG> type,
                                    MessageEncoder<MSG> encoder,
                                    MessageDecoder<MSG> decoder,
                                    MessageHandler<MSG> handler,
                                    NetworkDirection direction) {
    }

    private static final ConcurrentHashMap<String, ChannelService> CHANNELS = new ConcurrentHashMap<>();

    private final String channelId;
    private final String protocolVersion;
    private final Object lock = new Object();

    private final Map<Integer, MessageEntry<?>> byId = new ConcurrentHashMap<>();
    private final Map<Class<?>, Integer> typeToId = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<DispatchTask> queue = new ConcurrentLinkedQueue<>();

    private final AtomicInteger sentCount = new AtomicInteger();
    private final AtomicInteger deliveredCount = new AtomicInteger();

    private ChannelService(String channelId, String protocolVersion) {
        this.channelId = channelId;
        this.protocolVersion = protocolVersion;
    }

    /**
     * Fetch-or-create the channel for the given id and protocol version.
     *
     * @throws IllegalStateException if the same channel id was already registered with a different
     *                               protocol version (channel conflict)
     */
    public static ChannelService channel(String channelId, String protocolVersion) {
        if (channelId == null || channelId.isBlank()) {
            throw new IllegalArgumentException("channelId must not be blank");
        }
        if (protocolVersion == null || protocolVersion.isBlank()) {
            throw new IllegalArgumentException("protocolVersion must not be blank");
        }
        synchronized (CHANNELS) {
            ChannelService existing = CHANNELS.get(channelId);
            if (existing != null) {
                if (!existing.protocolVersion.equals(protocolVersion)) {
                    throw new IllegalStateException("channel conflict: '" + channelId
                            + "' registered with protocolVersion '" + existing.protocolVersion
                            + "', requested '" + protocolVersion + "'");
                }
                return existing;
            }
            ChannelService created = new ChannelService(channelId, protocolVersion);
            CHANNELS.put(channelId, created);
            return created;
        }
    }

    /** Channel identifier (Forge {@code ResourceLocation} string form, e.g. {@code modid:main}). */
    public String channelId() {
        return channelId;
    }

    /** Protocol version advertised on this channel. */
    public String protocolVersion() {
        return protocolVersion;
    }

    /** Number of registered message types. */
    public int messageCount() {
        return byId.size();
    }

    /** Number of messages enqueued for loopback delivery. */
    public int sentCount() {
        return sentCount.get();
    }

    /** Number of messages delivered to a handler after the encode/decode round-trip. */
    public int deliveredCount() {
        return deliveredCount.get();
    }

    /** Registered message types (immutable snapshot). */
    public Set<Class<?>> registeredTypes() {
        return Collections.unmodifiableSet(typeToId.keySet());
    }

    /** Whether the given message type has been registered on this channel. */
    public boolean isRegistered(Class<?> type) {
        return typeToId.containsKey(type);
    }

    // ------------------------------------------------------------------ register

    /**
     * Register a bidirectional message type.
     *
     * @throws IllegalArgumentException on an out-of-range message id or null argument
     * @throws IllegalStateException    on a duplicate message id or a duplicate message type
     */
    public <MSG> void registerMessage(int id,
                                      Class<MSG> type,
                                      MessageEncoder<MSG> encoder,
                                      MessageDecoder<MSG> decoder,
                                      MessageHandler<MSG> handler) {
        registerMessage(id, type, encoder, decoder, handler, NetworkDirection.BIDIRECTIONAL);
    }

    /**
     * Register a message type with an explicit direction and the full codec/handler triple.
     *
     * @throws IllegalArgumentException on an out-of-range message id or null argument
     * @throws IllegalStateException    on a duplicate message id or a duplicate message type
     */
    public <MSG> void registerMessage(int id,
                                      Class<MSG> type,
                                      MessageEncoder<MSG> encoder,
                                      MessageDecoder<MSG> decoder,
                                      MessageHandler<MSG> handler,
                                      NetworkDirection direction) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(encoder, "encoder");
        Objects.requireNonNull(decoder, "decoder");
        Objects.requireNonNull(handler, "handler");
        Objects.requireNonNull(direction, "direction");
        if (id < 0 || id > MAX_MESSAGE_ID) {
            throw new IllegalArgumentException(
                    "message id must be in 0.." + MAX_MESSAGE_ID + ": " + id);
        }
        synchronized (lock) {
            if (byId.containsKey(id)) {
                throw new IllegalStateException(
                        "duplicate message id " + id + " on channel '" + channelId + "'");
            }
            if (typeToId.containsKey(type)) {
                throw new IllegalStateException(
                        "message type already registered: " + type.getName());
            }
            MessageEntry<MSG> entry = new MessageEntry<>(
                    id, type, encoder, decoder, handler, direction);
            byId.put(id, entry);
            typeToId.put(type, id);
        }
    }

    // ------------------------------------------------------------------ send

    /** Enqueue a message (bidirectional loopback). */
    public <MSG> void send(MSG message) {
        send(message, NetworkDirection.BIDIRECTIONAL);
    }

    /** Enqueue a message for loopback delivery on the given direction. */
    public <MSG> void send(MSG message, NetworkDirection direction) {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(direction, "direction");
        if (!typeToId.containsKey(message.getClass())) {
            throw new IllegalArgumentException(
                    "unregistered message type: " + message.getClass().getName());
        }
        queue.add(new DispatchTask(message, direction));
        sentCount.incrementAndGet();
        drainLoopback();
    }

    /** Send a message client -> server (loopback queue; direction recorded in the context). */
    public <MSG> void sendToServer(MSG message) {
        send(message, NetworkDirection.CLIENT_TO_SERVER);
    }

    /** Send a message server -> client (loopback queue; direction recorded in the context). */
    public <MSG> void sendToClient(MSG message) {
        send(message, NetworkDirection.SERVER_TO_CLIENT);
    }

    /**
     * Drain every pending loopback task: encode → decode → invoke the registered handler.
     * Safe to call repeatedly; drains until the queue is empty.
     */
    public void drainLoopback() {
        DispatchTask task;
        while ((task = queue.poll()) != null) {
            dispatch(task);
        }
    }

    // ------------------------------------------------------------------ internals

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void dispatch(DispatchTask task) {
        MessageEntry<?> entry = resolveEntry(task.message());
        MessageEntry<Object> raw = (MessageEntry<Object>) entry;

        ByteArrayPacketBuffer writeBuffer = ByteArrayPacketBuffer.write();
        raw.encoder().encode(task.message(), writeBuffer);
        byte[] bytes = writeBuffer.toByteArray();

        ByteArrayPacketBuffer readBuffer = ByteArrayPacketBuffer.wrap(bytes);
        Object decoded = raw.decoder().decode(readBuffer);

        MessageContext context = new MessageContext(task.direction(), "loopback");
        raw.handler().handle(decoded, context);
        deliveredCount.incrementAndGet();
    }

    private MessageEntry<?> resolveEntry(Object message) {
        Integer id = typeToId.get(message.getClass());
        if (id == null) {
            throw new IllegalArgumentException(
                    "unregistered message type: " + message.getClass().getName());
        }
        MessageEntry<?> entry = byId.get(id);
        if (entry == null) {
            throw new IllegalStateException(
                    "no handler registered for message id " + id + " on channel '" + channelId + "'");
        }
        return entry;
    }

    /** Snapshot of registered message ids in declaration order (test/diagnostics helper). */
    public List<Integer> messageIds() {
        synchronized (lock) {
            return Collections.unmodifiableList(new ArrayList<>(byId.keySet()));
        }
    }
}
