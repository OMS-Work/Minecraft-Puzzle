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
 * 跨传输帧（中性字节信封，不引用平台/原版类型）。
 *
 * <p>出站帧由发送侧编码器产出后交给 {@link NetworkTransport}；入站帧由传输层读回后交给
 * {@link ChannelService} 按消息 id 解码、分侧派发。帧内只承载消息 id、方向与负载字节，
 * 不携带任何平台对象。</p>
 *
 * @param messageId 登记时绑定的整数消息 id（0..255）
 * @param direction 帧的传输方向
 * @param payload   编码后的负载字节（不含长度前缀）
 */
public record NetworkFrame(int messageId, NetworkDirection direction, byte[] payload) {

    public NetworkFrame {
        if (messageId < 0 || messageId > 255) {
            throw new IllegalArgumentException("message id must be in 0..255: " + messageId);
        }
        if (direction == null) {
            throw new IllegalArgumentException("direction must not be null");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
    }
}
