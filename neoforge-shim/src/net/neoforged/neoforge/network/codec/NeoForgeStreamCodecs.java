/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network.codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Extra stream codecs NeoForge adds on top of vanilla. */
public final class NeoForgeStreamCodecs {

    private NeoForgeStreamCodecs() {
    }

    /** Encodes an enum constant by ordinal. */
    public static <T extends Enum<T>> StreamCodec<ByteBuf, T> enumCodec(Class<T> enumClass) {
        T[] constants = enumClass.getEnumConstants();
        return StreamCodec.of(
                (buf, value) -> buf.writeByte(value.ordinal()),
                buf -> constants[buf.readByte()]);
    }
}
