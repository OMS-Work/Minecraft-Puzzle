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
package dev.puzzle.platform.forge.family.attachment;

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.NetworkTransport;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** 附件数据同步服务（阶段 E 补齐）。 */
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
        registerOn(channel, new MessageCodec());
        channel.attachTransport(transport);
        TRANSPORTS.put(side, transport);
        registerMessages();
    }

    /** Whether a transport is attached for {@code side}. */
    public static boolean hasTransport(LogicalSide side) {
        return side != null && TRANSPORTS.containsKey(side);
    }

    /** Register an owner and return its stable neutral reference. */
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

    /** Register an owner under a caller-chosen stable reference (used by the cross-process round trip so the remote endpoint knows the reference ahead of the first message). */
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

    /** Register the AttachmentSyncMessage codec and apply handler on the loopback channel and every side endpoint. */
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

    /** Send an attachment payload for owner. */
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

    /** Receive-side application: restore the message payload onto the registered target owner. */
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
