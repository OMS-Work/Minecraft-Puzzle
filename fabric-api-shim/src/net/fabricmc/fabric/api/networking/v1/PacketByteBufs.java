/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
