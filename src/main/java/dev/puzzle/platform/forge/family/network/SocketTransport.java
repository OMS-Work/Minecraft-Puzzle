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

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 跨进程 / 跨 JVM 的 TCP 套接字传输（中性实现，仅依赖 JDK {@link java.net}）。
 *
 * <p>帧格式：{@code varint 消息id} · {@code byte 方向序号} · {@code varint 负载长度} · {@code 负载字节}。
 * 入站帧由后台读取线程回灌给 {@link InboundConsumer}；出站帧在写锁内成帧写出。</p>
 *
 * <p><b>诚实限制</b>：本传输是独立进程间的真实 TCP 字节往返，<strong>尚未</strong>接入 Minecraft
 * 客户端/服务端的 Netty 通道（{@code ClientPacketListener} / {@code ServerGamePacketListenerImpl}）；
 * 真实 MC 连接联调在后续波次由 shim 层桥接。读取线程即网络线程，处理器在该线程回调，主线程切回未做。</p>
 */
public final class SocketTransport implements NetworkTransport {

    private static final int DIR_SERVER_TO_CLIENT = 0;
    private static final int DIR_CLIENT_TO_SERVER = 1;
    private static final int DIR_BIDIRECTIONAL = 2;

    private final Socket socket;
    private final InputStream in;
    private final OutputStream out;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicInteger deliveredFrames = new AtomicInteger();
    private volatile InboundConsumer consumer;
    private final Thread reader;

    private SocketTransport(Socket socket) throws IOException {
        this.socket = socket;
        this.in = socket.getInputStream();
        this.out = socket.getOutputStream();
        this.reader = new Thread(this::readLoop, "puzzle-net-socket-reader");
        this.reader.setDaemon(true);
        this.reader.start();
    }

    /** Open a client-side connection to {@code host}:{@code port}. */
    public static SocketTransport connect(String host, int port) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5_000);
        return new SocketTransport(socket);
    }

    /** Accept one connection on the already-bound server socket (server-side endpoint). */
    public static SocketTransport accept(ServerSocket serverSocket) throws IOException {
        return new SocketTransport(serverSocket.accept());
    }

    @Override
    public void attach(InboundConsumer consumer) {
        this.consumer = consumer;
    }

    @Override
    public synchronized void send(NetworkFrame frame) {
        if (closed.get()) {
            throw new IllegalStateException("socket transport is closed");
        }
        try {
            writeVarInt(out, frame.messageId());
            out.write(directionOrdinal(frame.direction()));
            byte[] payload = frame.payload();
            writeVarInt(out, payload.length);
            out.write(payload);
            out.flush();
        } catch (IOException exc) {
            close();
            throw new IllegalStateException("socket send failed: " + exc.getMessage(), exc);
        }
    }

    /** Frames delivered from the remote endpoint (diagnostics / tests). */
    public int deliveredFrames() {
        return deliveredFrames.get();
    }

    /** Whether this transport has been closed. */
    public boolean isClosed() {
        return closed.get();
    }

    /** Close the underlying socket and stop the reader thread. */
    public void close() {
        if (closed.compareAndSet(false, true)) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // best-effort close
            }
            reader.interrupt();
        }
    }

    // ------------------------------------------------------------------ internals

    private void readLoop() {
        while (!closed.get()) {
            try {
                int messageId = readMessageId(in);
                if (messageId < 0) {
                    // Peer closed at a frame boundary: this is the normal teardown path, not a
                    // truncated frame. Treat it as a clean stop instead of a reader exception.
                    break;
                }
                int directionOrdinal = in.read();
                if (directionOrdinal < 0) {
                    throw new EOFException("direction truncated");
                }
                int payloadLen = readVarInt(in);
                byte[] payload = new byte[payloadLen];
                int offset = 0;
                while (offset < payloadLen) {
                    int count = in.read(payload, offset, payloadLen - offset);
                    if (count < 0) {
                        throw new EOFException("payload truncated");
                    }
                    offset += count;
                }
                NetworkDirection direction = directionOf(directionOrdinal);
                InboundConsumer target = consumer;
                if (target != null) {
                    target.onInbound(new NetworkFrame(messageId, direction, payload));
                    deliveredFrames.incrementAndGet();
                }
            } catch (IOException | RuntimeException exc) {
                if (!closed.get()) {
                    close();
                }
                break;
            }
        }
    }

    /**
     * Read the leading message-id varint. Returns {@code -1} when the peer closed at a frame
     * boundary; any other short read after the first byte is reported as a truncated frame.
     */
    private static int readMessageId(InputStream in) throws IOException {
        int b = in.read();
        if (b < 0) {
            return -1;
        }
        int value = 0;
        int shift = 0;
        while (true) {
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift >= 35) {
                throw new IOException("varint too long");
            }
            b = in.read();
            if (b < 0) {
                throw new EOFException("varint truncated");
            }
        }
    }

    private static int directionOrdinal(NetworkDirection direction) {
        return switch (direction) {
            case SERVER_TO_CLIENT -> DIR_SERVER_TO_CLIENT;
            case CLIENT_TO_SERVER -> DIR_CLIENT_TO_SERVER;
            case BIDIRECTIONAL -> DIR_BIDIRECTIONAL;
        };
    }

    private static NetworkDirection directionOf(int ordinal) {
        return switch (ordinal) {
            case DIR_SERVER_TO_CLIENT -> NetworkDirection.SERVER_TO_CLIENT;
            case DIR_CLIENT_TO_SERVER -> NetworkDirection.CLIENT_TO_SERVER;
            default -> NetworkDirection.BIDIRECTIONAL;
        };
    }

    private static void writeVarInt(OutputStream out, int value) throws IOException {
        while ((value & ~0x7F) != 0) {
            out.write((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }

    private static int readVarInt(InputStream in) throws IOException {
        int value = 0;
        int shift = 0;
        while (true) {
            int b = in.read();
            if (b < 0) {
                throw new EOFException("varint truncated");
            }
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift >= 35) {
                throw new IOException("varint too long");
            }
        }
    }

    /** Stable text identifier for the remote endpoint (diagnostics). */
    public String remoteAddress() {
        if (socket.getRemoteSocketAddress() == null) {
            return "disconnected";
        }
        return socket.getRemoteSocketAddress().toString();
    }

    /** Hex dump helper for low-level diagnostics (not part of the protocol). */
    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /** UTF-8 decode helper for diagnostics (not part of the protocol). */
    static String utf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
