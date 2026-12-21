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

/** 配置档同步家族服务（阶段 G 补齐：SERVER → CLIENT 同步链路）。 */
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

    /** Fetch the side-aware endpoint for side, creating it on demand. */
    public static ChannelService endpoint(LogicalSide side) {
        Objects.requireNonNull(side, "side");
        return ENDPOINTS.computeIfAbsent(side,
                key -> ChannelService.endpoint(CHANNEL_ID, PROTOCOL_VERSION, key));
    }

    /** Attach the outbound/inbound transport for side. */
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

    /** Plug the receive-side applicator (idempotent; last call wins). */
    public static void setApplicator(BiConsumer<ConfigSyncMessage, MessageContext> handler) {
        applicator = Objects.requireNonNull(handler, "handler");
    }

    /** Register the ConfigSyncMessage codec and apply handler on the legacy loopback channel. */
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

    /** Broadcast the given server-side config sync messages to clients over the S2C channel. */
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
