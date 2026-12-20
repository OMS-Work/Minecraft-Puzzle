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
package dev.architectury.event;

/**
 * Architectury event: a registry of listeners plus an aggregating invoker.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.event.Event}. Concrete instances are
 * produced by {@link EventFactory}; the invoker applies the event's aggregator over the current
 * listener list.</p>
 *
 * @param <T> listener type
 */
public interface Event<T> {

    /** Aggregator applied to the current listener list; dispatched when the event fires. */
    T invoker();

    /** Register a listener. Duplicate registrations are ignored. */
    void register(T listener);

    /** Unregister a previously registered listener. */
    void unregister(T listener);

    /** Whether the given listener is currently registered. */
    boolean isRegistered(T listener);

    /** Remove every registered listener. */
    void clearListeners();
}
