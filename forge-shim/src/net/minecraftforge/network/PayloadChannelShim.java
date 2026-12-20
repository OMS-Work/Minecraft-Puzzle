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

import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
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
 * <p>与家族内核 {@code ChannelService} 的关系：本通道沿用 NeoForge 载荷桥接的既有模式，在 shim
 * 层维护类型→处理器映射；家族内核保持平台中性，不引用 Forge/原版载荷类型。整数 id 的旧式
 * {@link SimpleChannel} 流量仍走 {@code ChannelService}。</p>
 *
 * <p><b>诚实限制</b>：跨端频道列表交换与按方向/侧别的入站闸门尚未接入；{@link #isRemotePresent}
 * 仅按连接非空判定。主四线/网络线程处理器区分未实现，统一经 {@link RealConnectionDispatcher}
 * 派发。</p>
 */
final class PayloadChannelShim extends Channel<CustomPacketPayload> {

    /** Type id -> channel owning that payload (real-connection bridge lookup). */
    private static final Map<ResourceLocation, PayloadChannelShim> BY_TYPE = new ConcurrentHashMap<>();

    private final boolean optional;
    private final Channel.VersionTest clientAccepted;
    private final Channel.VersionTest serverAccepted;
    private final Map<ResourceLocation, PayloadEntry<?, ?>> payloads = new ConcurrentHashMap<>();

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

    /** Registered payload type ids (diagnostics / selftest snapshot). */
    Set<ResourceLocation> payloadTypeIds() {
        return Set.copyOf(payloads.keySet());
    }

    /** Number of registered payload types. */
    int payloadCount() {
        return payloads.size();
    }

    /**
     * Dispatch an already decoded inbound payload to its registered handler.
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
        entry.dispatch(payload, context);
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
