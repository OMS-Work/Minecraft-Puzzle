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
