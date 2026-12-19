/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

/**
 * 消息编码器：把消息写入中性 {@link PacketBuffer}。
 *
 * @param <MSG> 消息类型
 */
@FunctionalInterface
public interface MessageEncoder<MSG> {

    /** Encode {@code message} into {@code buffer}. */
    void encode(MSG message, PacketBuffer buffer);
}
