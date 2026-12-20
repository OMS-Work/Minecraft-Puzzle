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

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.payload.PayloadConnection;

/**
 * Forge {@code ChannelBuilder}（1.21.1 形状）。
 *
 * <p>复刻上游 {@code net.minecraftforge.network.ChannelBuilder} 的流式构造入口：
 * {@code ChannelBuilder.named(rl).networkProtocolVersion(n).optional().acceptedVersions(test)
 * .simpleChannel()}。产出的 {@link SimpleChannel} 委托既有 {@link NetworkRegistry} 体系
 * 注册到家族内核 {@code ChannelService}。</p>
 *
 * <p><b>诚实限制</b>：{@link Channel.VersionTest} 版本谓词与 optional 标记先按形状留存，
 * 尚未接入真实握手协商；家族内核当前按协议版本字符串精确相等匹配，跨进程连接的版本范围
 * 协商待平台连接接入后补全。</p>
 */
public final class ChannelBuilder {

    private final ResourceLocation name;
    private int networkProtocolVersion;
    private Channel.VersionTest clientAcceptedVersions;
    private Channel.VersionTest serverAcceptedVersions;
    private boolean optional;

    private ChannelBuilder(ResourceLocation name) {
        this.name = name;
    }

    /** Create a builder for the channel with the given name. */
    public static ChannelBuilder named(String channelName) {
        return named(ResourceLocation.parse(channelName));
    }

    /** Create a builder for the channel with the given location. */
    public static ChannelBuilder named(ResourceLocation channelName) {
        return new ChannelBuilder(channelName);
    }

    /** Record the impl protocol version advertised during login. */
    public ChannelBuilder networkProtocolVersion(int networkProtocolVersion) {
        if (networkProtocolVersion < 0) {
            throw new IllegalArgumentException("Invalid network protocol: " + networkProtocolVersion);
        }
        this.networkProtocolVersion = networkProtocolVersion;
        return this;
    }

    /** Apply the same version test to both client and server sides. */
    public ChannelBuilder acceptedVersions(Channel.VersionTest acceptedVersions) {
        return clientAcceptedVersions(acceptedVersions).serverAcceptedVersions(acceptedVersions);
    }

    /** Record the versions this client accepts. */
    public ChannelBuilder clientAcceptedVersions(Channel.VersionTest acceptedVersions) {
        this.clientAcceptedVersions = acceptedVersions;
        return this;
    }

    /** Record the versions this server accepts. */
    public ChannelBuilder serverAcceptedVersions(Channel.VersionTest acceptedVersions) {
        this.serverAcceptedVersions = acceptedVersions;
        return this;
    }

    /**
     * Allow a client to connect to a server missing this channel, and vice versa
     * (includes vanilla connections).
     */
    public ChannelBuilder optional() {
        this.optional = true;
        return this;
    }

    /** Only relax the server-side acceptance (server missing the channel). */
    public ChannelBuilder optionalServer() {
        this.optional = true;
        return this;
    }

    /** Only relax the client-side acceptance (client missing the channel). */
    public ChannelBuilder optionalClient() {
        this.optional = true;
        return this;
    }

    /** Build the {@link SimpleChannel} with this builder's configuration. */
    public SimpleChannel simpleChannel() {
        return NetworkRegistry.ChannelBuilder.named(name)
                .networkProtocolVersion(String.valueOf(networkProtocolVersion))
                .simpleChannel();
    }

    /**
     * Build the modern payload connection ({@code PayloadConnection<CustomPacketPayload>}).
     *
     * <p>Mirrors Forge 1.21.1 {@code ChannelBuilder.payloadChannel()}: the returned connection
     * opens protocol stages (configuration / login / play / any) whose flows register
     * {@link CustomPacketPayload} types with their stream codecs and handlers. The materialized
     * channel is backed by the shim payload registry, bridged inbound through
     * {@link ForgePayloadBridge}.</p>
     */
    public PayloadConnection<CustomPacketPayload> payloadChannel() {
        return new PayloadConnectionImpl(name, networkProtocolVersion, optional,
                clientAcceptedVersions, serverAcceptedVersions);
    }
}
