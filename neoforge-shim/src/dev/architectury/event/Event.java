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
