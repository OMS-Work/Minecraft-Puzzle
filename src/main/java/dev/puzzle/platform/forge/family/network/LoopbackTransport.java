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
