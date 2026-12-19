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
