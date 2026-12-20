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

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 可手动排空的入站队列调度器（自测 / 回退路径用）。
 *
 * <p>任务先入队，在 {@link #drain()} 被调用前绝不执行；排空时记录执行线程，用于断言
 * 「handler 在主线程执行、且队列排空前不执行」。真实连接上由 shim 层的主线程调度器替换。</p>
 */
public final class QueueInboundDispatcher implements InboundDispatcher {

    private final Deque<Runnable> queue = new ArrayDeque<>();
    private volatile String executingThread;

    @Override
    public void enqueue(Runnable task) {
        synchronized (queue) {
            queue.add(task);
        }
    }

    /** True while queued tasks have not been drained. */
    public boolean hasPending() {
        synchronized (queue) {
            return !queue.isEmpty();
        }
    }

    /** Drain every queued task on the calling thread, recording the thread that runs them. */
    public void drain() {
        Runnable task;
        synchronized (queue) {
            task = queue.pollFirst();
        }
        while (task != null) {
            executingThread = Thread.currentThread().getName();
            task.run();
            synchronized (queue) {
                task = queue.pollFirst();
            }
        }
    }

    /** Name of the thread that most recently drained the queue. */
    public String executingThread() {
        return executingThread;
    }

    @Override
    public boolean onMainThread() {
        return true;
    }
}
