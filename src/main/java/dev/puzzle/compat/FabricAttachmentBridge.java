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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** In-memory storage backing Fabric's {@code AttachmentTarget} defaults. */
public final class FabricAttachmentBridge {

    private static final Map<Object, IdentityHashMap<Object, Object>> DATA =
            Collections.synchronizedMap(new WeakHashMap<>());

    private FabricAttachmentBridge() {
    }

    public static Object get(Object holder, Object type) {
        if (holder == null || type == null) {
            return null;
        }
        synchronized (DATA) {
            IdentityHashMap<Object, Object> map = DATA.get(holder);
            return map == null ? null : map.get(type);
        }
    }

    public static boolean has(Object holder, Object type) {
        if (holder == null || type == null) {
            return false;
        }
        synchronized (DATA) {
            IdentityHashMap<Object, Object> map = DATA.get(holder);
            return map != null && map.containsKey(type);
        }
    }

    public static Object set(Object holder, Object type, Object value) {
        if (holder == null || type == null) {
            return null;
        }
        synchronized (DATA) {
            IdentityHashMap<Object, Object> map = DATA.computeIfAbsent(holder, ignored -> new IdentityHashMap<>());
            return map.put(type, value);
        }
    }

    public static Object remove(Object holder, Object type) {
        if (holder == null || type == null) {
            return null;
        }
        synchronized (DATA) {
            IdentityHashMap<Object, Object> map = DATA.get(holder);
            if (map == null) {
                return null;
            }
            Object previous = map.remove(type);
            if (map.isEmpty()) {
                DATA.remove(holder);
            }
            return previous;
        }
    }
}