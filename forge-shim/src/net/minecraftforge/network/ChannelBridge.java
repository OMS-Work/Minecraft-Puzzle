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

import dev.puzzle.platform.forge.family.network.MessageDecoder;
import dev.puzzle.platform.forge.family.network.MessageEncoder;
import dev.puzzle.platform.forge.family.network.PacketBuffer;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** 平台缓冲 ↔ 家族中性缓冲的桥接适配器（shim 层内部使用）。 */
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
