/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
