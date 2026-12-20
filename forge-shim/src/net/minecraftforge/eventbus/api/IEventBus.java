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

import java.util.function.Consumer;

/** Forge 6.x {@code IEventBus} surface. */
public interface IEventBus {

    void register(Object target);

    <T extends Event> void addListener(Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> eventType,
                                       Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                     Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                     EventPriority priority, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                     EventPriority priority, boolean receiveCancelled,
                                                                     Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                     EventPriority priority, boolean receiveCancelled,
                                                                     Class<T> eventType, Consumer<T> consumer);

    void unregister(Object target);

    boolean post(Event event);

    boolean post(Event event, IEventBusInvokeDispatcher dispatcher);

    default <T extends Event> T fire(T event) {
        post(event);
        return event;
    }

    default <T extends Event> T fire(T event, IEventBusInvokeDispatcher dispatcher) {
        post(event, dispatcher);
        return event;
    }

    void shutdown();

    void start();
}
