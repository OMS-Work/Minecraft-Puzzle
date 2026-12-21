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

/** 入站任务主线程调度挂钩（中性层）。 */
@FunctionalInterface
public interface InboundDispatcher {

    /** 把 handler 任务排入主线程队列；实现必须保证任务在队列被排空前不执行。 */
    void enqueue(Runnable task);

    /** 判定当前调用线程是否为主线程（自测与降级判断用）。 */
    default boolean onMainThread() {
        return true;
    }
}
