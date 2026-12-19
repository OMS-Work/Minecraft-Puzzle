/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

import java.util.Objects;

/**
 * 处理器回调上下文（中性描述，重构方案 §3.5）。
 *
 * @param direction 消息到达时的方向（loopback 派发时记录发送方向）
 * @param origin 派发来源标识；同 JVM loopback 为 {@code "loopback"}，真实跨端接入后由 shim 层填写
 */
public record MessageContext(NetworkDirection direction, String origin) {

    public MessageContext {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(origin, "origin");
    }
}
