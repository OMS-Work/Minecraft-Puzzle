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
package net.fabricmc.fabric.api.networking.v1;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

/** Fabric API helper factory for packet buffers (shim; matches fabric-networking-api-v1 surface). */
public final class PacketByteBufs {

    private static final FriendlyByteBuf EMPTY = new FriendlyByteBuf(Unpooled.EMPTY_BUFFER);

    private PacketByteBufs() {
    }

    public static FriendlyByteBuf empty() {
        return EMPTY;
    }

    public static FriendlyByteBuf create() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    public static FriendlyByteBuf readBytes(ByteBuf buf, int length) {
        return new FriendlyByteBuf(buf.readBytes(length));
    }

    public static FriendlyByteBuf readSlice(ByteBuf buf, int length) {
        return new FriendlyByteBuf(buf.readSlice(length));
    }

    public static FriendlyByteBuf readRetainedSlice(ByteBuf buf, int length) {
        return new FriendlyByteBuf(buf.readRetainedSlice(length));
    }

    public static FriendlyByteBuf copy(ByteBuf buf) {
        return new FriendlyByteBuf(buf.copy());
    }

    public static FriendlyByteBuf copy(ByteBuf buf, int start, int length) {
        return new FriendlyByteBuf(buf.copy(start, length));
    }

    public static FriendlyByteBuf slice(ByteBuf buf) {
        return new FriendlyByteBuf(buf.slice());
    }

    public static FriendlyByteBuf retainedSlice(ByteBuf buf) {
        return new FriendlyByteBuf(buf.retainedSlice());
    }

    public static FriendlyByteBuf slice(ByteBuf buf, int index, int length) {
        return new FriendlyByteBuf(buf.slice(index, length));
    }

    public static FriendlyByteBuf retainedSlice(ByteBuf buf, int index, int length) {
        return new FriendlyByteBuf(buf.retainedSlice(index, length));
    }

    public static FriendlyByteBuf duplicate(ByteBuf buf) {
        return new FriendlyByteBuf(buf.duplicate());
    }

    public static FriendlyByteBuf retainedDuplicate(ByteBuf buf) {
        return new FriendlyByteBuf(buf.retainedDuplicate());
    }
}
