/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.network;

/**
 * 消息解码器：从中性 {@link PacketBuffer} 读出消息。
 *
 * @param <MSG> 消息类型
 */
@FunctionalInterface
public interface MessageDecoder<MSG> {

    /** Decode a message from {@code buffer}. */
    MSG decode(PacketBuffer buffer);
}
