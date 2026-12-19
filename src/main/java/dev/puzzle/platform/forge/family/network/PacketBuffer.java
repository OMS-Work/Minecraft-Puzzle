/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

/**
 * 中性字节缓冲门面（重构方案 §3.5）。
 *
 * <p>家族内核不引用 {@code FriendlyByteBuf} / netty 等平台或原版类型；shim 适配器在两侧把
 * 平台缓冲桥接到本接口。编解码器只依赖本接口，保证家族代码在 Forge / NeoForge 配置档之间
 * 可复用。</p>
 */
public interface PacketBuffer {

    /** Write a Minecraft-style varint. */
    void writeVarInt(int value);

    /** Read a Minecraft-style varint. */
    int readVarInt();

    /** Write a 32-bit integer. */
    void writeInt(int value);

    /** Read a 32-bit integer. */
    int readInt();

    /** Write a UTF-8 string prefixed by its varint byte length. */
    void writeString(String value);

    /** Read a UTF-8 string prefixed by its varint byte length. */
    String readString();

    /** Write a boolean. */
    void writeBoolean(boolean value);

    /** Read a boolean. */
    boolean readBoolean();

    /** Write a raw byte array prefixed by its varint length. */
    void writeBytes(byte[] bytes);

    /** Read a raw byte array prefixed by its varint length. */
    byte[] readBytes();
}
