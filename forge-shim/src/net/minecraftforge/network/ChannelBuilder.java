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
package net.minecraftforge.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.payload.PayloadConnection;

/** Forge ChannelBuilder（1.21.1 形状）。 */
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

    /** Allow a client to connect to a server missing this channel, and vice versa (includes vanilla connections). */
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

    /** Build the modern payload connection (PayloadConnection ). */
    public PayloadConnection<CustomPacketPayload> payloadChannel() {
        return new PayloadConnectionImpl(name, networkProtocolVersion, optional,
                clientAcceptedVersions, serverAcceptedVersions);
    }
}
