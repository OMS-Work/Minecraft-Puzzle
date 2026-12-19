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
 * 应用到目标 owner。发送经同 JVM loopback 队列完成「编码 → 解码 → 应用」的真实往返。</p>
 *
 * <p><b>诚实限制</b>：当前只派发同 JVM loopback 队列，<strong>不</strong>建立真实跨进程
 * socket；方向仅记录进消息上下文，不做客户端/服务端分侧派发。真实网络接入在后续波次由
 * shim 层接平台连接与线程调度（并行 WS-F2 负责）。本服务只消费家族网络契约，不修改
 * {@code family.network} 包。</p>
 */
public final class AttachmentSyncService {

    /** Channel id for attachment sync messages (Forge {@code ResourceLocation} string form). */
    public static final String CHANNEL_ID = "puzzle:attachment";

    /** Protocol version advertised on the attachment sync channel. */
    public static final String PROTOCOL_VERSION = "1";

    private static final ChannelService CHANNEL =
            ChannelService.channel(CHANNEL_ID, PROTOCOL_VERSION);

    /** owner ref → owner; assignment is stable for the lifetime of this service. */
    private static final Map<String, Object> OWNERS = new ConcurrentHashMap<>();
    private static final Map<Object, String> OWNER_REFS = new ConcurrentHashMap<>();
    private static final AtomicInteger OWNER_SEQUENCE = new AtomicInteger();

    private static final AtomicInteger SENT = new AtomicInteger();
    private static final AtomicInteger APPLIED = new AtomicInteger();

    private static volatile boolean messagesRegistered;

    private AttachmentSyncService() {
    }

    /** The family channel backing attachment sync messages. */
    public static ChannelService channel() {
        return CHANNEL;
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

    /** Resolve the owner previously registered under {@code ref}, or {@code null} when unknown. */
    public static Object owner(String ref) {
        return ref == null ? null : OWNERS.get(ref);
    }

    /** Number of owners registered for attachment sync. */
    public static int ownerCount() {
        return OWNERS.size();
    }

    /**
     * Register the {@link AttachmentSyncMessage} codec and apply handler on the channel.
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
            CHANNEL.registerMessage(0, AttachmentSyncMessage.class,
                    (message, buffer) -> {
                        buffer.writeString(message.ownerRef());
                        buffer.writeString(message.key());
                        buffer.writeString(message.payload());
                    },
                    buffer -> new AttachmentSyncMessage(
                            buffer.readString(), buffer.readString(), buffer.readString()),
                    (message, context) -> apply(message));
            messagesRegistered = true;
        }
    }

    /**
     * Send an attachment payload for {@code owner} over the loopback channel. The message is
     * registered on first use; the loopback drain applies it to the target owner before this
     * method returns.
     *
     * @param owner   target owner (registered implicitly)
     * @param key     attachment key
     * @param payload neutral serializable payload (string form on the wire)
     */
    public static void sendAttach(Object owner, String key, Object payload) {
        registerMessages();
        String ref = registerOwner(owner);
        String wire = payload == null ? "" : String.valueOf(payload);
        CHANNEL.sendToServer(new AttachmentSyncMessage(ref, key, wire));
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
            return false;
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put(message.key(), message.payload());
        AttachmentService.global().importExport(owner, snapshot);
        APPLIED.incrementAndGet();
        return true;
    }

    /** Number of sync messages sent (loopback). */
    public static int sentCount() {
        return SENT.get();
    }

    /** Number of sync messages applied to a known owner. */
    public static int appliedCount() {
        return APPLIED.get();
    }
}
