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
