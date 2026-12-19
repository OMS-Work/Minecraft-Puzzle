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
