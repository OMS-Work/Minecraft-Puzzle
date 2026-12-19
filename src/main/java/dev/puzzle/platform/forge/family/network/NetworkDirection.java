/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

/**
 * 消息传输方向（Forge 系网络契约，重构方案 §3.5 网络子系统）。
 *
 * <p>本枚举是家族内核的中性描述，不引用任何平台/原版类型；具体的 {@code SimpleChannel} /
 * payload registrar 适配器在 shim 层把方向映射到 Forge/NeoForge 的发送语义。</p>
 */
public enum NetworkDirection {

    /** Server -> client (play phase). */
    SERVER_TO_CLIENT,

    /** Client -> server (play phase). */
    CLIENT_TO_SERVER,

    /** Bidirectional: the same message type may travel either way. */
    BIDIRECTIONAL;

    /** Whether this direction accepts messages travelling the given way. */
    public boolean accepts(NetworkDirection other) {
        return this == BIDIRECTIONAL || this == other;
    }
}
