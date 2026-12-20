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
 * 入站任务主线程调度挂钩（中性层）。
 *
 * <p>真实连接上的入站帧先在网络线程解码；平台 shim 提供本实现，把 handler 任务
 * 排队到服务端/客户端主线程执行（对齐 {@code enqueueWork}、NeoForge
 * {@code IPayloadContext.enqueueWork} 与 Fabric 主线程语义）。未注入时由家族内核
 * 直接在当前线程执行（loopback / 自测场景）。</p>
 */
@FunctionalInterface
public interface InboundDispatcher {

    /**
     * 把 handler 任务排入主线程队列；实现必须保证任务在队列被排空前不执行。
     *
     * @param task 已解码完成、可在主线程安全访问游戏状态的任务
     */
    void enqueue(Runnable task);

    /** 判定当前调用线程是否为主线程（自测与降级判断用）。 */
    default boolean onMainThread() {
        return true;
    }
}
