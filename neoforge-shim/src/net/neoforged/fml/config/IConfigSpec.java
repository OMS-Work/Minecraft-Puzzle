/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.config;

/** Marker for config specs; Puzzle keeps values in memory for now. */
public interface IConfigSpec {

    /** Validation hook; the shim accepts every value. */
    default void correct(com.electronwill.nightconfig.core.CommentedConfig config) {
    }

    default boolean isCorrect(com.electronwill.nightconfig.core.CommentedConfig config) {
        return true;
    }

    default boolean isCorrect(com.electronwill.nightconfig.core.UnmodifiableCommentedConfig config) {
        return true;
    }
}
