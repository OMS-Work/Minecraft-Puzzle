/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

/**
 * 消息处理器：往返到达后被回调。
 *
 * @param <MSG> 消息类型
 */
@FunctionalInterface
public interface MessageHandler<MSG> {

    /** Invoked when {@code message} arrives on this channel. */
    void handle(MSG message, MessageContext context);
}
