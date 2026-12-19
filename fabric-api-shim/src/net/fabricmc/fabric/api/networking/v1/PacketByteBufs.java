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
