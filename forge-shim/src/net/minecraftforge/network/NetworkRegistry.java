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

import dev.puzzle.platform.forge.family.network.LogicalSide;
import net.minecraft.resources.ResourceLocation;

/**
 * Forge {@code NetworkRegistry}（1.21.1 形状）。
 *
 * <p>{@link ChannelBuilder} 复现
 * {@code NetworkRegistry.ChannelBuilder.named(rl).networkProtocolVersion("1").simpleChannel()}
 * 入口；产出的 {@link SimpleChannel} 委托家族内核 {@code ChannelService} 完成消息编解码与派发。
 * 未指定侧别时保留既有同 JVM loopback 行为；指定侧别后按客户端/服务端分侧派发，并记录
 * {@code clientAcceptedVersions} / {@code serverAcceptedVersions} 供握手比对。</p>
 *
 * <p>版本范围表达式（如 {@code "[1,2)"}）待接入真实平台协商后补全；当前最小实现为精确相等匹配，
 * 通配符 {@code "*"} 接受任意版本。</p>
 */
public final class NetworkRegistry {

    private NetworkRegistry() {
    }

    /** Forge channel builder (1.21.1 shape). */
    public static final class ChannelBuilder {

        private final ResourceLocation name;
        private String protocolVersion = "1";
        private LogicalSide side;
        private String clientAccepted;
        private String serverAccepted;

        private ChannelBuilder(ResourceLocation name) {
            this.name = name;
        }

        public static ChannelBuilder named(ResourceLocation name) {
            return new ChannelBuilder(name);
        }

        public ChannelBuilder networkProtocolVersion(String version) {
            this.protocolVersion = version;
            return this;
        }

        /** Record the versions this client accepts (Forge {@code clientAcceptedVersions}). */
        public ChannelBuilder clientAcceptedVersions(String version) {
            this.clientAccepted = version;
            return this;
        }

        /** Record the versions this server accepts (Forge {@code serverAcceptedVersions}). */
        public ChannelBuilder serverAcceptedVersions(String version) {
            this.serverAccepted = version;
            return this;
        }

        /** Mark the channel endpoint as running on the given logical side. */
        public ChannelBuilder side(LogicalSide endpointSide) {
            this.side = endpointSide;
            return this;
        }

        public SimpleChannel simpleChannel() {
            if (side == null) {
                return new SimpleChannel(name, protocolVersion);
            }
            return new SimpleChannel(name, protocolVersion, side,
                    clientAccepted == null ? protocolVersion : clientAccepted,
                    serverAccepted == null ? protocolVersion : serverAccepted);
        }
    }
}
