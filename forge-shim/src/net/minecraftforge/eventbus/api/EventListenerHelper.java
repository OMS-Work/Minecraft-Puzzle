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
package net.minecraftforge.eventbus.api;

import net.minecraftforge.eventbus.ListenerList;
import net.minecraftforge.eventbus.internal.Cache;

import java.lang.annotation.Annotation;

/**
 * Caches the {@link ListenerList} per event class, plus the cancelable / {@code HasResult}
 * annotation lookups, mirrored after {@code net.minecraftforge.eventbus.api.EventListenerHelper}
 * in {@code eventbus-6.2.33.jar} (shape verified with {@code javap}).
 *
 * <p>Each cache is a {@link Cache} (concurrent or copy-on-write backend, selectable the same
 * way as the reference bus). Each event class's list is linked to its superclass list, matching
 * the reference parent chain that lets a subclass event see the parent's registered listeners.</p>
 */
public final class EventListenerHelper {

    private static final ListenerList EVENTS_LIST = new ListenerList();

    private static final Cache<Class<?>, ListenerList> LISTS = Cache.create();
    private static final Cache<Class<?>, Boolean> CANCELABLE = Cache.create();
    private static final Cache<Class<?>, Boolean> HAS_RESULT = Cache.create();

    private EventListenerHelper() {
    }

    /** Returns the cached listener list for the given event class. */
    public static ListenerList getListenerList(Class<?> type) {
        return getListenerListInternal(type, false);
    }

    static ListenerList getListenerListInternal(Class<?> type, boolean child) {
        if (type == Event.class) {
            return EVENTS_LIST;
        }
        ListenerList list = LISTS.computeIfAbsent(type, EventListenerHelper::computeListenerList);
        return child ? new ListenerList(list) : list;
    }

    private static ListenerList computeListenerList(Class<?> type) {
        Class<?> superType = type.getSuperclass();
        ListenerList parent = superType != null && Event.class.isAssignableFrom(superType)
                ? getListenerListInternal(superType, false)
                : null;
        return new ListenerList(parent);
    }

    /** Whether the event class carries {@link Cancelable}, scanning the superclass chain. */
    public static boolean isCancelable(Class<?> type) {
        return hasAnnotation(type, Cancelable.class, CANCELABLE);
    }

    /** Whether the event class carries {@link Event.HasResult}, scanning the superclass chain. */
    public static boolean hasResult(Class<?> type) {
        return hasAnnotation(type, Event.HasResult.class, HAS_RESULT);
    }

    private static boolean hasAnnotation(Class<?> type, Class<? extends Annotation> annotation,
            Cache<Class<?>, Boolean> cache) {
        return Boolean.TRUE.equals(cache.computeIfAbsent(type, scanned -> {
            for (Class<?> current = scanned; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                if (current.isAnnotationPresent(annotation)) {
                    return Boolean.TRUE;
                }
            }
            return Boolean.FALSE;
        }));
    }
}
