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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 通道版本握手载荷（真实连接）。
 *
 * <p>进世界前后交换通道标识与本地协议版本；对端按家族 {@link dev.puzzle.platform.forge.family.network.ProtocolVersion}
 * 表达式校验，不匹配时以可读错误断开连接。载荷类型在 {@code PayloadChannel.CODECS} 注册，
 * 避免编码阶段抛出 "Unknown custom packet payload"。</p>
 */
public record HandshakePayload(String channelId, String version) implements CustomPacketPayload {

    /** Shared handshake payload type id used across Fabric / NeoForge / Forge bridges. */
    public static final CustomPacketPayload.Type<HandshakePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("puzzle", "handshake"));

    public static final StreamCodec<FriendlyByteBuf, HandshakePayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.channelId());
                buf.writeUtf(payload.version());
            },
            buf -> new HandshakePayload(buf.readUtf(), buf.readUtf()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
