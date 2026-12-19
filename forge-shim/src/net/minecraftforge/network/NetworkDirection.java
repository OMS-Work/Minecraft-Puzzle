/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.network;

/**
 * Forge 消息方向（1.21.1 {@code SimpleChannel} 形状）。
 *
 * <p>映射到家族内核的中性方向枚举；本枚举只做平台侧语义标签，不承载真实连接。为避免与家族类型
 * 同名简单名冲突，家族类型一律以全限定名引用。</p>
 */
public enum NetworkDirection {

    /** Server -> client. */
    SERVER_TO_CLIENT(dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT),

    /** Client -> server. */
    CLIENT_TO_SERVER(dev.puzzle.platform.forge.family.network.NetworkDirection.CLIENT_TO_SERVER),

    /** Bidirectional. */
    BIDIRECTIONAL(dev.puzzle.platform.forge.family.network.NetworkDirection.BIDIRECTIONAL);

    private final dev.puzzle.platform.forge.family.network.NetworkDirection family;

    NetworkDirection(dev.puzzle.platform.forge.family.network.NetworkDirection family) {
        this.family = family;
    }

    /** Family-neutral direction this Forge direction maps to. */
    public dev.puzzle.platform.forge.family.network.NetworkDirection toFamily() {
        return family;
    }
}
