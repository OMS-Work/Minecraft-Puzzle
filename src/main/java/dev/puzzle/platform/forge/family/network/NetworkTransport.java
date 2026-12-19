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
 * 家族网络传输抽象（中立契约，不引用平台/原版类型）。
 *
 * <p>{@link ChannelService} 只依赖本接口：出站帧由 {@link #send(NetworkFrame)} 交给传输层，
 * 入站帧由 {@link #attach(InboundConsumer)} 回灌给服务。具体实现可以是同 JVM 内存队列
 * （{@link LoopbackTransport}）、跨进程 TCP 套接字（{@link SocketTransport}），或后续接入的
 * 真实平台 Netty 通道。</p>
 */
public interface NetworkTransport {

    /**
     * Push an encoded outbound frame to the other endpoint.
     *
     * @param frame encoded frame (message id + direction + payload bytes)
     */
    void send(NetworkFrame frame);

    /**
     * Attach the inbound consumer that decodes and dispatches incoming frames.
     *
     * @param consumer receiver invoked on the transport's inbound path
     */
    void attach(InboundConsumer consumer);

    /** Inbound frame receiver (called by the transport implementation). */
    @FunctionalInterface
    interface InboundConsumer {

        /** Invoked when a frame arrives from the other endpoint. */
        void onInbound(NetworkFrame frame);
    }
}
