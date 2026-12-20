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

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 同 JVM 内存队列传输（既有 loopback 行为保留）。
 *
 * <p>出站帧进入本队列，由 {@link #drain()} 回灌给已挂载的入站消费者；不建立任何套接字，
 * 不跨进程。真实跨端传输见 {@link SocketTransport}。</p>
 */
public final class LoopbackTransport implements NetworkTransport {

    private final ConcurrentLinkedQueue<NetworkFrame> queue = new ConcurrentLinkedQueue<>();
    private volatile InboundConsumer consumer;

    @Override
    public void send(NetworkFrame frame) {
        queue.add(frame);
    }

    @Override
    public void attach(InboundConsumer consumer) {
        this.consumer = consumer;
    }

    /** Drain every pending frame to the attached consumer; safe to call repeatedly. */
    public void drain() {
        InboundConsumer target = consumer;
        NetworkFrame frame;
        while ((frame = queue.poll()) != null) {
            if (target != null) {
                target.onInbound(frame);
            }
        }
    }

    /** Number of frames still queued (diagnostics / tests). */
    public int pendingCount() {
        return queue.size();
    }
}
