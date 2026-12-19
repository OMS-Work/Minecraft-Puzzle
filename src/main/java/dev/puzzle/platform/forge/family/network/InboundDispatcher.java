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
