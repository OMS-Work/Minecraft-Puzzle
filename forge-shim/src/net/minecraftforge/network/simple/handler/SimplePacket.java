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
package net.minecraftforge.network.simple.handler;

import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Forge 1.21.1 {@code SimplePacket}（handler 协议载荷形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.simple.handler.SimplePacket}：载荷实现本接口，
 * 入站时由 {@code PayloadHandlerFlow} 取出连接上按 {@code AttributeKey} 绑定的上下文对象，
 * 再回调 {@link #handle(Object, CustomPayloadEvent.Context)}。返回值对应上游
 * {@code CustomPayloadEvent} 是否已被处理器消费。</p>
 *
 * @param <C> 连接上下文类型（由 {@code protocol(AttributeKey<C>, NetworkProtocol)} 绑定）
 */
public interface SimplePacket<C> {

    /**
     * Handle an inbound packet on its target side.
     *
     * @param context resolved context attached to the connection under the handler key,
     *                {@code null} when the connection carries no such attribute
     * @param event   per-payload event context (connection / sender / side)
     * @return {@code true} when the packet was consumed by this handler
     */
    boolean handle(C context, CustomPayloadEvent.Context event);
}
