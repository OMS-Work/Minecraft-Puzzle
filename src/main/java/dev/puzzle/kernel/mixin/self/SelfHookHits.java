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
package dev.puzzle.kernel.mixin.self;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Static hit counters and probe callback receivers for the self-owned native injector. */
public final class SelfHookHits {

    private static final Map<String, AtomicInteger> HITS = new ConcurrentHashMap<>();

    private SelfHookHits() {
    }

    /** Records one hit under {@code tag}; thread-safe, grows lazily. */
    public static void increment(String tag) {
        HITS.computeIfAbsent(tag, k -> new AtomicInteger()).incrementAndGet();
    }

    /** Returns the recorded hit count for {@code tag} (0 when never hit). */
    public static int count(String tag) {
        AtomicInteger counter = HITS.get(tag);
        return counter == null ? 0 : counter.get();
    }

    /** Clears all counters; probe-only helper. */
    public static void reset() {
        HITS.clear();
    }

    // --- Offline real-target probe receivers -----------------------------------------------
    // Signatures mirror the @Inject descriptor recorded against the real vanilla method so the
    // generated INVOKESTATIC matches the pushed operand stack.

    /** HEAD callback for {@code Mth#clamp(III)I} (static, three int arguments). */
    public static void onClampHead(int a, int b, int c) {
        increment("inject-head:Mth.clamp(III)I");
    }

    /** HEAD callback for {@code BlockState#asState()} (instance method, receiver only). */
    public static void onAsStateHead(Object self) {
        increment("inject-head:BlockState.asState");
    }
}
