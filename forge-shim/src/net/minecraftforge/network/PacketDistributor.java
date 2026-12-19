/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
