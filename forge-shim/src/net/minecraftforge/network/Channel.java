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

import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.Objects;

/**
 * Forge {@code Channel} 抽象基类（1.21.1 形状）。
 *
 * <p>复刻上游 {@code net.minecraftforge.network.Channel} 的公共形状：频道名、协议版本、
 * 远端存在性判定、载荷编解码与收发。具体消息编解码、派发与传输由 {@link SimpleChannel}
 * 及 {@code payload.PayloadChannelShim} 各自对接家族内核 {@code ChannelService} / 载荷桥接；
 * 外层泛型与连接方法对齐上游，供模组的方法引用与类型解析在编译/加载期落到同一形状。</p>
 *
 * <p><b>诚实限制</b>：{@link VersionTest} 版本谓词先按形状留存，尚未接入真实握手协商；
 * {@link #isRemotePresent(Connection)} 目前只按连接非空判定，跨端频道列表交换待平台连接接入后补全。</p>
 */
public abstract class Channel<MSG> {

    protected final ResourceLocation name;
    protected final int protocolVersion;

    protected Channel(ResourceLocation name, int protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
    }

    /** The channel identifier advertised during the handshake. */
    public ResourceLocation getName() {
        return name;
    }

    /** The impl protocol version advertised during login. */
    public int getProtocolVersion() {
        return protocolVersion;
    }

    /**
     * Whether the remote endpoint on the given connection knows this channel.
     *
     * <p>Honest limitation: the channel-list handshake exchange is not wired yet; this returns
     * {@code true} when a live connection is present. The real {@code NetworkInstance} remote-present
     * check is restored once the platform connection handshake lands.
     */
    public boolean isRemotePresent(Connection connection) {
        return connection != null;
    }

    /** Encode {@code message} into {@code buf} using this channel's registered codec. */
    public abstract void encode(FriendlyByteBuf buf, MSG message);

    /** Send {@code message} over the given connection (payload wrapped in a vanilla custom packet). */
    public void send(MSG message, Connection connection) {
        if (message == null || connection == null) {
            return;
        }
        Packet<?> packet = toVanillaPacket(connection, message);
        if (packet != null) {
            connection.send(packet);
        }
    }

    /** Send {@code message} back to the peer that owns the given context. */
    public void reply(MSG message, CustomPayloadEvent.Context context) {
        if (message == null || context == null) {
            return;
        }
        Connection connection = context.getConnection();
        if (connection != null) {
            connection.send(toVanillaPacket(connection, message));
        }
    }

    /** Wrap a channel message in the vanilla custom-payload packet for this connection's flow. */
    protected Packet<?> toVanillaPacket(Connection connection, MSG message) {
        if (message instanceof CustomPacketPayload payload) {
            if (connection != null && connection.getReceiving() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) {
                return new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(payload);
            }
            return new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(payload);
        }
        return null;
    }

    /**
     * Version compatibility predicate used during the login handshake.
     *
     * <p>Status 描述远端是否知晓本频道；只有 {@link Status#PRESENT} 时版本号参数才有效。</p>
     */
    @FunctionalInterface
    public interface VersionTest {

        /** Accept a vanilla (unmodified) remote connection. */
        VersionTest ACCEPT_VANILLA = (status, version) -> status == Status.VANILLA;

        /** Accept a modded remote that does not list this channel. */
        VersionTest ACCEPT_MISSING = (status, version) -> status == Status.MISSING;

        /** Accept only an exact protocol-version match against a present channel. */
        static VersionTest exact(int version) {
            return (status, remoteVersion) -> status == Status.PRESENT && version == remoteVersion;
        }

        /**
         * Test whether the remote side may connect.
         *
         * @param status       what the remote knows about this channel
         * @param remoteVersion protocol version presented by the remote (only valid when
         *                      {@code status == Status.PRESENT})
         * @return {@code true} to allow the connection
         */
        boolean accepts(Status status, int remoteVersion);

        /** Logical negation of this test. */
        default VersionTest negate() {
            return (status, version) -> !accepts(status, version);
        }

        /** Short-circuiting logical AND with another test. */
        default VersionTest and(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) && other.accepts(status, version);
        }

        /** Short-circuiting logical OR with another test. */
        default VersionTest or(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) || other.accepts(status, version);
        }

        /** Whether the remote knows about this channel. */
        enum Status {
            /** Remote is unmodified vanilla; no channel list was exchanged. */
            VANILLA,
            /** Remote is modded but its channel list does not include this channel. */
            MISSING,
            /** Remote sent the channel list and this channel is present. */
            PRESENT
        }
    }
}
