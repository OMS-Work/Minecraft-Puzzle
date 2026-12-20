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

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;

/**
 * Forge 1.21.1 {@code NetworkProtocol}（协议阶段形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.NetworkProtocol}：静态阶段常量
 * {@link #PLAY} / {@link #LOGIN} / {@link #CONFIGURATION}，包装对应的 vanilla
 * {@link ConnectionProtocol}。本 shim 暂不实现按阶段构建 vanilla packet 的完整路径；
 * 真实收发由 {@link Channel} / {@link PacketDistributor} 完成，阶段常量用于载荷通道的
 * {@code protocol(NetworkProtocol)} 选择。</p>
 *
 * <p><b>诚实限制</b>：{@code buildPacket(PacketFlow, Channel, MSG)} 尚未在本类实现；
 * 出站打包走 {@link Channel#toVanillaPacket(Connection, Object)}。</p>
 */
public final class NetworkProtocol<B extends FriendlyByteBuf> {

    /** Play stage, using the registry-aware byte buffer. */
    public static final NetworkProtocol<RegistryFriendlyByteBuf> PLAY =
            new NetworkProtocol<>(ConnectionProtocol.PLAY);

    /** Login stage. */
    public static final NetworkProtocol<FriendlyByteBuf> LOGIN =
            new NetworkProtocol<>(ConnectionProtocol.LOGIN);

    /** Configuration stage. */
    public static final NetworkProtocol<FriendlyByteBuf> CONFIGURATION =
            new NetworkProtocol<>(ConnectionProtocol.CONFIGURATION);

    private final ConnectionProtocol protocol;

    private NetworkProtocol(ConnectionProtocol protocol) {
        this.protocol = protocol;
    }

    /** The vanilla connection protocol this stage maps to. */
    public ConnectionProtocol toVanilla() {
        return protocol;
    }

    @Override
    public String toString() {
        return protocol.toString();
    }
}
