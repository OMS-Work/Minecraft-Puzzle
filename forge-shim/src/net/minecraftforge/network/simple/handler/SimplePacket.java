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
