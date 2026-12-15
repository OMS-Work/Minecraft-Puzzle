/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Set;

/** Adds a repository source, replacing the immutable source set when necessary. */
public final class VoiceChatBridge {

    private VoiceChatBridge() {
    }

    @SuppressWarnings("unchecked")
    public static void addSource(Object repository, Object source) {
        try {
            Field field = repository.getClass().getDeclaredField("sources");
            field.setAccessible(true);
            Set<Object> sources = (Set<Object>) field.get(repository);
            try {
                sources.add(source);
            } catch (UnsupportedOperationException immutable) {
                Set<Object> copy = new LinkedHashSet<>(sources);
                copy.add(source);
                field.set(repository, copy);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] voicechat source add failed: " + failure);
        }
    }
}
