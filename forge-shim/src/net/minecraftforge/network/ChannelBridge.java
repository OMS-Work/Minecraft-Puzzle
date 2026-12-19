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

import dev.puzzle.platform.forge.family.network.MessageDecoder;
import dev.puzzle.platform.forge.family.network.MessageEncoder;
import dev.puzzle.platform.forge.family.network.PacketBuffer;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 平台缓冲 ↔ 家族中性缓冲的桥接适配器（shim 层内部使用）。
 *
 * <p>Forge 侧编解码器以 {@link FriendlyByteBuf} 为参数；家族服务只认中性 {@link PacketBuffer}。
 * 适配器在两侧之间复制原始字节：编码时把 FBB 内容排空写入家族缓冲，解码时把家族字节包成 FBB
 * 再交给探针解码器。</p>
 *
 * <p><b>诚实限制</b>：FBB 实例在适配器内按需分配；当前只用于同 JVM loopback 往返，不代表真实
 * 跨端连接的缓冲生命周期已接入。</p>
 */
final class ChannelBridge {

    private ChannelBridge() {
    }

    /** Wrap a Forge encoder into a family {@link MessageEncoder}. */
    static <MSG> MessageEncoder<MSG> wrapEncoder(BiConsumer<MSG, FriendlyByteBuf> encoder) {
        return (message, buffer) -> {
            FriendlyByteBuf fbb = new FriendlyByteBuf(Unpooled.buffer());
            encoder.accept(message, fbb);
            byte[] bytes = new byte[fbb.readableBytes()];
            fbb.readBytes(bytes);
            buffer.writeBytes(bytes);
        };
    }

    /** Wrap a Forge decoder into a family {@link MessageDecoder}. */
    static <MSG> MessageDecoder<MSG> wrapDecoder(Function<FriendlyByteBuf, MSG> decoder) {
        return buffer -> {
            byte[] bytes = buffer.readBytes();
            FriendlyByteBuf fbb = new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
            return decoder.apply(fbb);
        };
    }
}
