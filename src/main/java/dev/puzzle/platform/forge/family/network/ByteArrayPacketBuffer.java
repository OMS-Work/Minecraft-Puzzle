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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * 家族内核自有的内存字节缓冲实现（loopback 往返用）。
 *
 * <p>写入实例由 {@link #write()} 创建，调用 {@link #toByteArray()} 取快照；读取实例由
 * {@link #wrap(byte[])} 在快照字节上创建。两个模式分离，避免读写游标互相干扰。</p>
 *
 * <p>仅用于同 JVM 的 loopback 队列往返；真实跨端序列化由 shim 层接平台缓冲完成。</p>
 */
public final class ByteArrayPacketBuffer implements PacketBuffer {

    private final ByteArrayOutputStream out;
    private final ByteArrayInputStream in;

    private ByteArrayPacketBuffer(ByteArrayOutputStream out, ByteArrayInputStream in) {
        this.out = out;
        this.in = in;
    }

    /** Create a write-mode buffer. */
    public static ByteArrayPacketBuffer write() {
        return new ByteArrayPacketBuffer(new ByteArrayOutputStream(), null);
    }

    /** Create a read-mode buffer over the given bytes. */
    public static ByteArrayPacketBuffer wrap(byte[] data) {
        Objects.requireNonNull(data, "data");
        return new ByteArrayPacketBuffer(null, new ByteArrayInputStream(data));
    }

    /** Snapshot the written bytes (write mode only). */
    public byte[] toByteArray() {
        return out.toByteArray();
    }

    private void writeByte(int value) {
        out.write(value & 0xFF);
    }

    private int readByte() {
        int b = in.read();
        if (b < 0) {
            throw new IllegalStateException("buffer underflow while reading packet");
        }
        return b;
    }

    @Override
    public void writeVarInt(int value) {
        while ((value & ~0x7F) != 0) {
            writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        writeByte(value);
    }

    @Override
    public int readVarInt() {
        int value = 0;
        int shift = 0;
        while (true) {
            int b = readByte();
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift >= 35) {
                throw new IllegalStateException("varint too long");
            }
        }
    }

    @Override
    public void writeInt(int value) {
        writeByte(value >>> 24);
        writeByte(value >>> 16);
        writeByte(value >>> 8);
        writeByte(value);
    }

    @Override
    public int readInt() {
        return (readByte() << 24) | (readByte() << 16) | (readByte() << 8) | readByte();
    }

    @Override
    public void writeString(String value) {
        Objects.requireNonNull(value, "value");
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(bytes.length);
        out.write(bytes, 0, bytes.length);
    }

    @Override
    public String readString() {
        int length = readVarInt();
        if (length < 0) {
            throw new IllegalStateException("negative string length");
        }
        byte[] bytes = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = in.read(bytes, offset, length - offset);
            if (count < 0) {
                throw new IllegalStateException("buffer underflow while reading string");
            }
            offset += count;
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    @Override
    public void writeBoolean(boolean value) {
        writeByte(value ? 1 : 0);
    }

    @Override
    public boolean readBoolean() {
        return readByte() != 0;
    }

    @Override
    public void writeBytes(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        writeVarInt(bytes.length);
        out.write(bytes, 0, bytes.length);
    }

    @Override
    public byte[] readBytes() {
        int length = readVarInt();
        if (length < 0) {
            throw new IllegalStateException("negative byte array length");
        }
        byte[] bytes = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = in.read(bytes, offset, length - offset);
            if (count < 0) {
                throw new IllegalStateException("buffer underflow while reading bytes");
            }
            offset += count;
        }
        return bytes;
    }
}
