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

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Forge 消息方向（1.21.1 {@code NetworkDirection} 形状）。
 *
 * <p>映射到家族内核的中性方向枚举；本枚举只做平台侧语义标签，不承载真实连接。为避免与家族类型
 * 同名简单名冲突，家族类型一律以全限定名引用。常量名对齐上游 {@code NetworkDirection}：
 * {@code PLAY_TO_CLIENT} / {@code PLAY_TO_SERVER} 等为既有方向的别名。</p>
 */
public enum NetworkDirection {

    /** Server -> client. */
    SERVER_TO_CLIENT(dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT),

    /** Client -> server. */
    CLIENT_TO_SERVER(dev.puzzle.platform.forge.family.network.NetworkDirection.CLIENT_TO_SERVER),

    /** Bidirectional. */
    BIDIRECTIONAL(dev.puzzle.platform.forge.family.network.NetworkDirection.BIDIRECTIONAL);

    private final dev.puzzle.platform.forge.family.network.NetworkDirection family;

    NetworkDirection(dev.puzzle.platform.forge.family.network.NetworkDirection family) {
        this.family = family;
    }

    /** Client-bound play direction (Forge {@code PLAY_TO_CLIENT}). */
    public static final NetworkDirection PLAY_TO_CLIENT = SERVER_TO_CLIENT;

    /** Server-bound play direction (Forge {@code PLAY_TO_SERVER}). */
    public static final NetworkDirection PLAY_TO_SERVER = CLIENT_TO_SERVER;

    /** Client-bound login direction. */
    public static final NetworkDirection LOGIN_TO_CLIENT = SERVER_TO_CLIENT;

    /** Server-bound login direction. */
    public static final NetworkDirection LOGIN_TO_SERVER = CLIENT_TO_SERVER;

    /** Client-bound configuration direction. */
    public static final NetworkDirection CONFIGURATION_TO_CLIENT = SERVER_TO_CLIENT;

    /** Server-bound configuration direction. */
    public static final NetworkDirection CONFIGURATION_TO_SERVER = CLIENT_TO_SERVER;

    /** Family-neutral direction this Forge direction maps to. */
    public dev.puzzle.platform.forge.family.network.NetworkDirection toFamily() {
        return family;
    }

    /**
     * Wrap a channel message in the vanilla custom-payload packet for this direction.
     *
     * @param channel channel the message belongs to (shape parity; encoding is resolved per payload
     *                type on the receiving side)
     * @param message message payload
     * @param <T>     packet listener type
     * @param <MSG>   payload type
     * @return vanilla custom-payload packet ready to send
     * @throws IllegalArgumentException if the message is not a {@link CustomPacketPayload}
     */
    public <T extends PacketListener, MSG> Packet<T> buildPacket(Channel<MSG> channel, MSG message) {
        if (!(message instanceof CustomPacketPayload payload)) {
            throw new IllegalArgumentException(
                    "payload channel message must be a CustomPacketPayload: "
                            + (message == null ? "null" : message.getClass().getName()));
        }
        if (family == dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT) {
            return (Packet<T>) new ClientboundCustomPayloadPacket(payload);
        }
        return (Packet<T>) new ServerboundCustomPayloadPacket(payload);
    }
}
