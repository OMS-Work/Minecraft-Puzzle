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
