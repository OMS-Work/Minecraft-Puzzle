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
package dev.puzzle.platform.forge.family.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Forge 系共享网络频道服务（重构方案 §3.5 / §4.1 阶段 F）。 */
public final class ChannelService {

    /** Maximum message id in the 1.21.1 SimpleChannel protocol byte range. */
    public static final int MAX_MESSAGE_ID = 255;

    private record MessageEntry<MSG>(int id,
                                    Class<MSG> type,
                                    MessageEncoder<MSG> encoder,
                                    MessageDecoder<MSG> decoder,
                                    MessageHandler<MSG> handler,
                                    NetworkDirection direction) {
    }

    private static final ConcurrentHashMap<String, ChannelService> CHANNELS = new ConcurrentHashMap<>();

    /** All live endpoints (legacy loopback channels plus side-aware endpoints), registered so the real-connection bridges can route an inbound frame by channel id. */
    private static final Set<ChannelService> ENDPOINTS = ConcurrentHashMap.newKeySet();

    /** Register an endpoint for channel-id routing (idempotent). */
    private static void registerEndpoint(ChannelService service) {
        Objects.requireNonNull(service, "service");
        ENDPOINTS.add(service);
    }

    /** Find the endpoint registered under the given channel id, if any. */
    public static ChannelService find(String channelId) {
        if (channelId == null) {
            return null;
        }
        ChannelService legacy = CHANNELS.get(channelId);
        if (legacy != null) {
            return legacy;
        }
        for (ChannelService service : ENDPOINTS) {
            if (channelId.equals(service.channelId)) {
                return service;
            }
        }
        return null;
    }

    /** All registered endpoints (immutable snapshot). */
    public static Set<ChannelService> endpoints() {
        return Set.copyOf(ENDPOINTS);
    }

    /** Clear registered endpoints (between test scenarios). */
    public static void clearEndpoints() {
        ENDPOINTS.clear();
    }

    private final String channelId;
    private final String protocolVersion;
    private final LogicalSide side;
    private final ProtocolVersion handshake;
    private final Object lock = new Object();

    private final Map<Integer, MessageEntry<?>> byId = new ConcurrentHashMap<>();
    private final Map<Class<?>, Integer> typeToId = new ConcurrentHashMap<>();
    private final LoopbackTransport loopback = new LoopbackTransport();

    private volatile NetworkTransport transport;

    private volatile InboundDispatcher dispatcher;

    private final AtomicInteger sentCount = new AtomicInteger();
    private final AtomicInteger deliveredCount = new AtomicInteger();
    private final AtomicInteger rejectedCount = new AtomicInteger();

    private ChannelService(String channelId, String protocolVersion, LogicalSide side,
                           String clientAccepted, String serverAccepted) {
        this.channelId = channelId;
        this.protocolVersion = protocolVersion;
        this.side = side;
        this.handshake = ProtocolVersion.advertise(protocolVersion, clientAccepted, serverAccepted);
        this.loopback.attach(this::onInbound);
    }

    /** Fetch-or-create the legacy loopback channel for the given id and protocol version. */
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
                            + "' registered with protocol version '" + existing.protocolVersion
                            + "', requested '" + protocolVersion + "'");
                }
                return existing;
            }
            ChannelService created = new ChannelService(channelId, protocolVersion, null,
                    protocolVersion, protocolVersion);
            CHANNELS.put(channelId, created);
            registerEndpoint(created);
            return created;
        }
    }

    /** Create an independent side-aware endpoint channel (not registered in the static map, so two endpoints of the same id can coexist in one JVM — e.g. an in-process client/server pair). */
    public static ChannelService endpoint(String channelId, String protocolVersion, LogicalSide side) {
        return endpoint(channelId, protocolVersion, side, protocolVersion, protocolVersion);
    }

    /** Create an independent side-aware endpoint channel with explicit accepted-version sets. */
    public static ChannelService endpoint(String channelId, String protocolVersion, LogicalSide side,
                                          String clientAccepted, String serverAccepted) {
        Objects.requireNonNull(channelId, "channelId");
        Objects.requireNonNull(protocolVersion, "protocolVersion");
        Objects.requireNonNull(side, "side");
        ChannelService service = new ChannelService(channelId, protocolVersion, side,
                clientAccepted, serverAccepted);
        registerEndpoint(service);
        return service;
    }

    /** Channel identifier (Forge {@code ResourceLocation} string form, e.g. {@code modid:main}). */
    public String channelId() {
        return channelId;
    }

    /** Protocol version advertised on this channel. */
    public String protocolVersion() {
        return protocolVersion;
    }

    /** Logical side this endpoint runs on; {@code null} for the legacy loopback channel. */
    public LogicalSide side() {
        return side;
    }

    /** Number of registered message types. */
    public int messageCount() {
        return byId.size();
    }

    /** Number of messages enqueued for delivery. */
    public int sentCount() {
        return sentCount.get();
    }

    /** Number of messages delivered to a handler after the encode/decode round-trip. */
    public int deliveredCount() {
        return deliveredCount.get();
    }

    /** Number of inbound frames rejected for the wrong side/direction or unknown message id. */
    public int rejectedCount() {
        return rejectedCount.get();
    }

    /** Registered message types (immutable snapshot). */
    public Set<Class<?>> registeredTypes() {
        return Collections.unmodifiableSet(typeToId.keySet());
    }

    /** Whether the given message type has been registered on this channel. */
    public boolean isRegistered(Class<?> type) {
        return typeToId.containsKey(type);
    }

    /** Register a bidirectional message type. */
    public <MSG> void registerMessage(int id,
                                      Class<MSG> type,
                                      MessageEncoder<MSG> encoder,
                                      MessageDecoder<MSG> decoder,
                                      MessageHandler<MSG> handler) {
        registerMessage(id, type, encoder, decoder, handler, NetworkDirection.BIDIRECTIONAL);
    }

    /** Register a message type with an explicit direction and the full codec/handler triple. */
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

    /** Attach the outbound/inbound transport. */
    public void attachTransport(NetworkTransport attached) {
        Objects.requireNonNull(attached, "attached");
        this.transport = attached;
        attached.attach(this::onInbound);
    }

    /** The currently attached transport; {@code null} on the legacy loopback path. */
    public NetworkTransport transport() {
        return transport;
    }

    /** Attach the main-thread dispatcher that defers inbound handler execution. */
    public void setInboundDispatcher(InboundDispatcher inboundDispatcher) {
        this.dispatcher = inboundDispatcher;
    }

    /** The dispatcher currently attached; {@code null} means direct execution on the inbound thread. */
    public InboundDispatcher dispatcher() {
        return dispatcher;
    }

    /** Whether the remote endpoint's protocol version is accepted on this side. */
    public boolean acceptsVersion(String remoteVersion) {
        return handshake.accepts(side, remoteVersion);
    }

    /** The accepted-version expression for this endpoint's side (used in mismatch disconnect messages). */
    public String acceptedExpression() {
        return side == LogicalSide.SERVER ? handshake.serverAccepted() : handshake.clientAccepted();
    }

    /** Reject a mismatched handshake. */
    public void assertHandshake(String remoteVersion) {
        handshake.assertAccepted(side, remoteVersion);
    }

    /** Enqueue a message (bidirectional loopback). */
    public <MSG> void send(MSG message) {
        send(message, NetworkDirection.BIDIRECTIONAL);
    }

    /** Enqueue a message for delivery on the given direction. */
    public <MSG> void send(MSG message, NetworkDirection direction) {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(direction, "direction");
        if (!typeToId.containsKey(message.getClass())) {
            throw new IllegalArgumentException(
                    "unregistered message type: " + message.getClass().getName());
        }
        dispatchOutbound(message, direction);
    }

    /** Send a message client -> server. */
    public <MSG> void sendToServer(MSG message) {
        send(message, NetworkDirection.CLIENT_TO_SERVER);
    }

    /** Send a message server -> client. */
    public <MSG> void sendToClient(MSG message) {
        send(message, NetworkDirection.SERVER_TO_CLIENT);
    }

    /** Drain every pending legacy loopback frame: encode → decode → invoke the registered handler. */
    public void drainLoopback() {
        loopback.drain();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void dispatchOutbound(Object message, NetworkDirection direction) {
        MessageEntry entry = resolveEntry(message);
        ByteArrayPacketBuffer writeBuffer = ByteArrayPacketBuffer.write();
        entry.encoder().encode(message, writeBuffer);
        byte[] payload = writeBuffer.toByteArray();
        NetworkFrame frame = new NetworkFrame(entry.id(), direction, payload);
        sentCount.incrementAndGet();
        if (transport != null) {
            transport.send(frame);
        } else {
            loopback.send(frame);
            drainLoopback();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void onInbound(NetworkFrame frame) {
        MessageEntry<?> entry = byId.get(frame.messageId());
        if (entry == null) {
            rejectedCount.incrementAndGet();
            return;
        }
        if (!sideAccepts(entry.direction(), frame.direction(), side)) {
            rejectedCount.incrementAndGet();
            return;
        }
        MessageEntry<Object> raw = (MessageEntry<Object>) entry;
        ByteArrayPacketBuffer readBuffer = ByteArrayPacketBuffer.wrap(frame.payload());
        Object decoded = raw.decoder().decode(readBuffer);
        String origin = (transport == null || transport instanceof LoopbackTransport)
                ? "loopback" : "socket";
        MessageContext context = new MessageContext(frame.direction(), side, origin, false);
        Runnable task = () -> {
            raw.handler().handle(decoded, context);
            deliveredCount.incrementAndGet();
        };
        if (dispatcher != null) {
            dispatcher.enqueue(task);
        } else {
            task.run();
        }
    }

    /** Shim inbound entry for a payload already decoded by the platform codec (Forge third route over a vanilla custom-payload packet). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void dispatchInboundObject(Object message, NetworkDirection arrived, String origin) {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(arrived, "arrived");
        MessageEntry<?> entry = resolveEntry(message);
        if (!sideAccepts(entry.direction(), arrived, side)) {
            rejectedCount.incrementAndGet();
            return;
        }
        MessageEntry<Object> raw = (MessageEntry<Object>) entry;
        MessageContext context = new MessageContext(arrived, side, origin, false);
        Runnable task = () -> {
            raw.handler().handle(message, context);
            deliveredCount.incrementAndGet();
        };
        if (dispatcher != null) {
            dispatcher.enqueue(task);
        } else {
            task.run();
        }
    }

    /** Per-side gating: a registered message is only handled on its target side. */
    private boolean sideAccepts(NetworkDirection registered, NetworkDirection arrived, LogicalSide side) {
        if (side == null) {
            return true;
        }
        if (registered == NetworkDirection.BIDIRECTIONAL) {
            return true;
        }
        if (registered == NetworkDirection.CLIENT_TO_SERVER) {
            return side == LogicalSide.SERVER;
        }
        return side == LogicalSide.CLIENT;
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
