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
package net.minecraftforge.network;

/**
 * 发送目标分发器最小形状（1.21.1 {@code PacketDistributor}）。
 *
 * <p>当前 loopback 阶段只把目标映射到方向：{@link PacketTarget#SERVER} 走 client→server，
 * 其余目标走 server→client。按玩家/实体/区块/距离的真实收件人路由在后续波次接入平台连接后补全。</p>
 */
public final class PacketDistributor {

    /** Recipient selection (Forge {@code PacketDistributor.PacketTarget} shape). */
    public enum PacketTarget {
        /** To the integrated/server connection. */
        SERVER,
        /** To every connected player. */
        ALL,
        /** To a single player. */
        PLAYER,
        /** To everyone tracking an entity. */
        TRACKING_ENTITY,
        /** To everyone tracking a chunk. */
        TRACKING_CHUNK,
        /** To everyone near a position. */
        NEAR
    }

    private PacketDistributor() {
    }

    /** Route {@code message} to {@code channel} according to {@code target} (loopback mapping). */
    public static <MSG> void send(SimpleChannel channel, PacketTarget target, MSG message) {
        if (channel == null || target == null || message == null) {
            return;
        }
        if (target == PacketTarget.SERVER) {
            channel.sendToServer(message);
        } else {
            channel.sendToClient(message);
        }
    }
}
